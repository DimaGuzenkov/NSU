import re
import csv
from collections import defaultdict

def parse_log_to_csv(log_file_path, output_csv_path):
    re_timestamp = re.compile(r'(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z)')
    re_proc_started = re.compile(r'PROC_STARTED videoId=(\d+) queue=(\w+) waitMs=(\d+)')
    re_ffmpeg_completed = re.compile(r'FFmpeg completed in (\d+)s')
    re_done = re.compile(r'✅ \[(FAST|SLOW|FREE)\] videoId=(\d+) done in (\d+)s')
    re_published = re.compile(r'Published video\.processed: videoId=(\d+)')
    re_qualities = re.compile(r'videoId=(\d+) processed, qualities=\[Quality\[name=(\w+)')
    re_queued = re.compile(r'📥 Queued video \d+: fast=\d+, slow=\d+, fastQ=(\d+), slowQ=(\d+)')

    thread_state = {}
    videos = defaultdict(lambda: {
        'fast': {'proc_started': None, 'waitMs': None, 'executor': None, 'worker_type': None,
                 'queue_at_start': None, 'ffmpeg_duration': None, 'done_in': None, 'processed_time': None},
        'slow': {'proc_started': None, 'waitMs': None, 'executor': None, 'worker_type': None,
                 'queue_at_start': None, 'ffmpeg_duration': None, 'done_in': None, 'processed_time': None}
    })
    pending_published = {}

    fastQ = 0
    slowQ = 0

    with open(log_file_path, 'r', encoding='utf-8') as f:
        for line in f:
            if not line.strip():
                continue

            ts_match = re_timestamp.search(line)
            if not ts_match:
                continue
            timestamp = ts_match.group(1)

            brackets = re.findall(r'\[([^\]]+)\]', line)
            thread = brackets[1].strip() if len(brackets) > 1 else None

            # Обновление размеров очередей
            m = re_queued.search(line)
            if m:
                fastQ = int(m.group(1))
                slowQ = int(m.group(2))
                continue

            # PROC_STARTED
            m = re_proc_started.search(line)
            if m:
                vid = int(m.group(1))
                queue = m.group(2)          # 'fast' или 'slow'
                waitMs = int(m.group(3))
                videos[vid][queue]['proc_started'] = timestamp
                videos[vid][queue]['waitMs'] = waitMs
                # Фиксируем длину очереди в момент старта (до уменьшения)
                if queue == 'fast':
                    videos[vid][queue]['queue_at_start'] = fastQ
                    fastQ = max(0, fastQ - 1)
                else:
                    videos[vid][queue]['queue_at_start'] = slowQ
                    slowQ = max(0, slowQ - 1)
                if thread:
                    videos[vid][queue]['executor'] = thread
                    if thread.startswith('fast-'):
                        videos[vid][queue]['worker_type'] = 'FAST'
                    elif thread.startswith('slow-'):
                        videos[vid][queue]['worker_type'] = 'SLOW'
                    elif thread.startswith('free-'):
                        videos[vid][queue]['worker_type'] = 'FREE'
                    thread_state[thread] = {'videoId': vid, 'queue': queue}
                continue

            # FFmpeg completed
            m = re_ffmpeg_completed.search(line)
            if m:
                duration = int(m.group(1))
                if thread and thread in thread_state:
                    state = thread_state[thread]
                    vid = state['videoId']
                    queue = state['queue']
                    videos[vid][queue]['ffmpeg_duration'] = duration
                continue

            # ✅ [FAST/SLOW/FREE] videoId=... done in Xs
            m = re_done.search(line)
            if m:
                worker_type = m.group(1)
                vid = int(m.group(2))
                done_in = int(m.group(3))
                if thread and thread in thread_state and thread_state[thread]['videoId'] == vid:
                    queue = thread_state[thread]['queue']
                    videos[vid][queue]['done_in'] = done_in
                    videos[vid][queue]['worker_type'] = worker_type
                    del thread_state[thread]
                continue

            # Published video.processed
            m = re_published.search(line)
            if m:
                vid = int(m.group(1))
                pending_published[vid] = timestamp
                continue

            # videoId=... processed, qualities=[...]
            m = re_qualities.search(line)
            if m:
                vid = int(m.group(1))
                quality_name = m.group(2)
                queue = 'fast' if quality_name == '360p' else 'slow'
                if vid in pending_published:
                    videos[vid][queue]['processed_time'] = pending_published.pop(vid)
                continue

    # Запись CSV
    with open(output_csv_path, 'w', newline='', encoding='utf-8') as csvfile:
        fieldnames = [
            'videoId',
            'fast_proc_started', 'fast_waitMs', 'fast_executor', 'fast_worker_type', 'fast_queue_at_start',
            'fast_ffmpeg_duration', 'fast_done_in', 'fast_processed_time',
            'slow_proc_started', 'slow_waitMs', 'slow_executor', 'slow_worker_type', 'slow_queue_at_start',
            'slow_ffmpeg_duration', 'slow_done_in', 'slow_processed_time'
        ]
        writer = csv.DictWriter(csvfile, fieldnames=fieldnames)
        writer.writeheader()

        for vid in sorted(videos.keys()):
            row = {'videoId': vid}
            for q in ['fast', 'slow']:
                for key in ['proc_started', 'waitMs', 'executor', 'worker_type', 'queue_at_start',
                            'ffmpeg_duration', 'done_in', 'processed_time']:
                    row[f'{q}_{key}'] = videos[vid][q][key]
            writer.writerow(row)

    print(f"✅ Готово! CSV сохранён в {output_csv_path}")

if __name__ == "__main__":
    parse_log_to_csv('processor-service.log', 'video_processing_full.csv')