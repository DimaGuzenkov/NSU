from flask import render_template, redirect, url_for, flash, request, abort
from flask_login import login_required, current_user
from models import db, Course, Lesson, Assignment, AssignmentFile, File
from forms import CourseForm, EditCourseForm, AssignmentForm
from utils import create_files, delete_files
from . import teacher_bp


@teacher_bp.route('/assignment/create/<int:lesson_id>', methods=['GET', 'POST'])
@login_required
def create_assignment(lesson_id):
    if not current_user.teacher:
        abort(403)
    lesson = Lesson.query.get_or_404(lesson_id)
    if lesson.course.teacher_id != current_user.id:
        abort(403)
    form = AssignmentForm()
    if form.validate_on_submit():
        assignment = Assignment(
            lesson_id=lesson_id,
            title=form.title.data,
            description=form.description.data,
            max_score=form.max_score.data,
            due_date=form.due_date.data
        )
        db.session.add(assignment)
        db.session.commit()

        files = create_files(request.files.getlist('files'))
        for file in files:
            assignment_file = AssignmentFile(file_id=file.id, assignment_id=assignment.id)
            db.session.add(assignment_file)

        db.session.commit()
        flash('Задание создано', 'success')
        return redirect(url_for('teacher.course_detail', course_id=lesson.course_id))
    return render_template('teacher/assignment_form.html', form=form, lesson=lesson)


@teacher_bp.route('/assignment/edit/<int:assignment_id>', methods=['GET', 'POST'])
@login_required
def edit_assignment(assignment_id):
    if not current_user.teacher:
        abort(403)
    assignment = Assignment.query.get_or_404(assignment_id)
    if assignment.lesson.course.teacher_id != current_user.id:
        abort(403)
    form = AssignmentForm(obj=assignment)
    if form.validate_on_submit():
        assignment.title = form.title.data
        assignment.description = form.description.data
        assignment.max_score = form.max_score.data
        assignment.due_date = form.due_date.data
        db.session.commit()

        delete_files(request.form.getlist('delete_files'))

        files = create_files(request.files.getlist('files'))
        for file in files:
            assignment_file = AssignmentFile(file_id=file.id, assignment_id=assignment.id)
            db.session.add(assignment_file)

        db.session.commit()
        flash('Задание обновлено', 'success')
        return redirect(url_for('teacher.course_detail', course_id=assignment.lesson.course_id))

    existing_files = File.query.join(AssignmentFile).join(Assignment).filter(Assignment.id == assignment_id).all()
    return render_template('teacher/assignment_form.html',
                           form=form,
                           assignment=assignment,
                           existing_files=existing_files)

@teacher_bp.route('/assignment/delete/<int:assignment_id>')
@login_required
def delete_assignment(assignment_id):
    if not current_user.teacher:
        abort(403)
    assignment = Assignment.query.get_or_404(assignment_id)
    if assignment.lesson.course.teacher_id != current_user.id:
        abort(403)
    course_id = assignment.lesson.course_id
    db.session.delete(assignment)
    db.session.commit()
    flash('Задание удалено', 'success')
    return redirect(url_for('teacher.course_detail', course_id=course_id))
