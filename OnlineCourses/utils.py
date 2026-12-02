import os
import uuid
from datetime import date

from flask import current_app
from sqlalchemy import func, text
from werkzeug.utils import secure_filename

from models import File, db, Submission, Assignment, Lesson, Enrollment, Certificate


def allowed_file(filename):
    return '.' in filename and filename.rsplit('.', 1)[1].lower() in current_app.config['ALLOWED_EXTENSIONS']


def create_file(file):
    if not file or not allowed_file(file.filename):
        return None

    filename = secure_filename(file.filename)
    unique_filename = f"{uuid.uuid4().hex}_{filename}"
    file_path = os.path.join(current_app.config['UPLOAD_FOLDER'], unique_filename)
    os.makedirs(os.path.dirname(file_path), exist_ok=True)
    file.save(file_path)

    return File(file_path=file_path, file_type=file.content_type, file_name=file.filename)


def create_files(uploaded_files):
    files = []
    for file in uploaded_files:
        if file and file.filename:
            file_record = create_file(file)
            files.append(file_record)
            db.session.add(file_record)
            db.session.flush()

    return files


def delete_files(file_ids):
    for file_id_str in file_ids:
        try:
            file_id = int(file_id_str)
            file_record = File.query.get_or_404(file_id)
            print(file_record, file_id)
            if os.path.exists(file_record.file_path):
                os.remove(file_record.file_path)
            db.session.delete(file_record)
        except (ValueError, Exception):
            continue
    db.session.commit()


def update_student_progress(student_id, course_id):
    total_assignments = db.session.query(Assignment).join(Lesson).filter(Lesson.course_id == course_id).count()

    if total_assignments == 0:
        progress = 100
    else:
        graded = db.session.query(Submission).join(Assignment).join(Lesson).filter(
            Lesson.course_id == course_id,
            Submission.student_id == student_id,
            Submission.score.isnot(None)
        ).count()
        progress = int((graded / total_assignments) * 100)

    enrollment = Enrollment.query.filter_by(student_id=student_id, course_id=course_id).first()
    if enrollment:
        enrollment.progress_percent = progress
        if progress == 100 and enrollment.status != 'completed':
            enrollment.status = 'completed'
            db.session.commit()
            check_and_grant_certificate(student_id, course_id)
        else:
            db.session.commit()


def check_and_grant_certificate(student_id, course_id, threshold=60):
    existing = Certificate.query.filter_by(student_id=student_id, course_id=course_id).first()
    if existing:
        return

    result = db.session.query(
        func.avg(Submission.score / Assignment.max_score * 100).label('avg_score')
    ).join(Assignment, Submission.assignment_id == Assignment.id) \
        .join(Lesson, Assignment.lesson_id == Lesson.id) \
        .filter(Lesson.course_id == course_id, Submission.student_id == student_id, Submission.score.isnot(None)) \
        .first()

    avg_score = result.avg_score if result.avg_score is not None else 0

    if avg_score >= threshold:
        cert = Certificate(
            student_id=student_id,
            course_id=course_id,
            final_score=avg_score,
            completion_date=date.today()
        )
        db.session.add(cert)
        db.session.commit()


def is_assignment_expired(assignment_id):
    db.session.execute(
        text("CALL IsAssignmentExpired(:aid, @expired)"),
        {'aid': assignment_id}
    )
    result = db.session.execute(text("SELECT @expired")).scalar()
    db.session.commit()
    return bool(result)