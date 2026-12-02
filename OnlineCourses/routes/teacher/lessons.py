from flask import render_template, redirect, url_for, flash, abort, request
from flask_login import login_required, current_user

from forms import LessonForm
from models import db, Lesson, LessonFile, File
from utils import create_file, create_files, delete_files
from . import teacher_bp


@teacher_bp.route('/lesson/create/<int:course_id>', methods=['GET', 'POST'])
@login_required
def create_lesson(course_id):
    if not current_user.teacher:
        abort(403)

    form = LessonForm()
    if form.validate_on_submit():
        lesson = Lesson(
            course_id=course_id,
            title=form.title.data,
            duration=form.duration.data,
            order_number=form.order_number.data
        )
        db.session.add(lesson)
        db.session.commit()  # нужно получить id урока до добавления файлов

        files = create_files(request.files.getlist('files'))
        for file in files:
            lesson_file = LessonFile(file_id=file.id, lesson_id=lesson.id)
            db.session.add(lesson_file)

        db.session.commit()
        flash('Урок добавлен', 'success')
        return redirect(url_for('teacher.course_detail', course_id=course_id))
    return render_template('teacher/lesson_form.html', form=form, course_id=course_id)


@teacher_bp.route('/lesson/edit/<int:lesson_id>', methods=['GET', 'POST'])
@login_required
def edit_lesson(lesson_id):
    if not current_user.teacher:
        abort(403)
    lesson = Lesson.query.get_or_404(lesson_id)
    if lesson.course.teacher_id != current_user.id:
        abort(403)
    form = LessonForm(obj=lesson)
    if form.validate_on_submit():
        lesson.title = form.title.data
        lesson.duration = form.duration.data
        lesson.order_number = form.order_number.data
        db.session.commit()

        delete_files(request.form.getlist('delete_files'))

        files = create_files(request.files.getlist('files'))
        for file in files:
            lesson_file = LessonFile(file_id=file.id, lesson_id=lesson.id)
            db.session.add(lesson_file)

        db.session.commit()
        flash('Урок обновлён', 'success')
        return redirect(url_for('teacher.course_detail', course_id=lesson.course_id))

    existing_files = File.query.join(LessonFile).join(Lesson).filter(Lesson.id == lesson_id).all()
    return render_template('teacher/lesson_form.html',
                           form=form,
                           course_id=lesson.course_id,
                           lesson=lesson,
                           existing_files=existing_files)

@teacher_bp.route('/lesson/delete/<int:lesson_id>')
@login_required
def delete_lesson(lesson_id):
    if not current_user.teacher:
        abort(403)
    lesson = Lesson.query.get_or_404(lesson_id)
    if lesson.course.teacher_id != current_user.id:
        abort(403)
    course_id = lesson.course_id
    db.session.delete(lesson)
    db.session.commit()
    flash('Урок удалён', 'success')
    return redirect(url_for('teacher.course_detail', course_id=course_id))