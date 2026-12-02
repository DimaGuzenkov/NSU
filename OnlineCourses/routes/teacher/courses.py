from datetime import date

from flask import render_template, redirect, url_for, flash, request, abort
from flask_login import login_required, current_user
from models import db, Course
from forms import CourseForm, EditCourseForm
from . import teacher_bp


@teacher_bp.route('/dashboard')
@login_required
def dashboard():
    if not current_user.teacher:
        abort(403)

    all_courses = Course.query.filter_by(teacher_id=current_user.id).all()

    draft_courses = [c for c in all_courses if c.status == 'draft']
    planned_courses = [c for c in all_courses if c.status == 'planned']
    active_courses = [c for c in all_courses if c.status == 'active']
    finished_courses = [c for c in all_courses if c.status == 'finished']

    return render_template('teacher/dashboard.html',
                           draft_courses=draft_courses,
                           planned_courses=planned_courses,
                           active_courses=active_courses,
                           finished_courses=finished_courses)


@teacher_bp.route('/course/create', methods=['GET', 'POST'])
@login_required
def create_course():
    if not current_user.teacher:
        abort(403)
    form = CourseForm()
    if form.validate_on_submit():
        course = Course(
            title=form.title.data,
            subject=form.subject.data,
            max_students=form.max_students.data,
            difficulty_level=form.difficulty_level.data,
            start_date=form.start_date.data,
            end_date=form.end_date.data,
            teacher_id=current_user.id,
            description=form.description.data
        )
        db.session.add(course)
        db.session.commit()
        flash('Курс создан!', 'success')
        return redirect(url_for('teacher.dashboard'))
    return render_template('teacher/course_form.html', form=form)

@teacher_bp.route('/course/<int:course_id>')
@login_required
def course_detail(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id:
        abort(403)
    return render_template('teacher/course_detail.html', course=course)


@teacher_bp.route('/course/edit/<int:course_id>', methods=['GET', 'POST'])
@login_required
def edit_course(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id or course.status != 'draft':
        abort(403)
    form = EditCourseForm(obj=course)
    if form.validate_on_submit():
        course.title = form.title.data
        course.subject = form.subject.data
        course.max_students = form.max_students.data
        course.difficulty_level = form.difficulty_level.data
        course.start_date = form.start_date.data
        course.end_date = form.end_date.data
        course.description = form.description.data
        db.session.commit()
        flash('Курс обновлён', 'success')
        return redirect(url_for('teacher.course_detail', course_id=course_id))
    return render_template('teacher/course_form.html', form=form, course=course)

# --- Удаление курса (с подтверждением) ---
@teacher_bp.route('/course/delete/<int:course_id>')
@login_required
def delete_course(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id or course.status != 'draft':
        abort(403)
    # В модели настроено cascade, поэтому удаление курса удалит модули, уроки, задания и т.д.
    db.session.delete(course)
    db.session.commit()
    flash('Курс удалён', 'success')
    return redirect(url_for('teacher.dashboard'))


@teacher_bp.route('/course/<int:course_id>/publish')
@login_required
def publish_course(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id:
        abort(403)
    if course.status == 'draft':
        course.status = 'planned'
        db.session.commit()
        flash('Курс опубликован. Теперь студенты могут видеть курс и записываться, но выполнять задания начнут после старта курса.', 'success')
    else:
        flash('Опубликовать можно только черновик.', 'warning')
    return redirect(url_for('teacher.course_detail', course_id=course.id))


@teacher_bp.route('/course/<int:course_id>/start')
@login_required
def start_course(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id:
        abort(403)
    if course.status == 'planned':
        course.status = 'active'
        course.start_date = date.today()
        db.session.commit()
        flash('Курс начат.', 'success')
    else:
        flash('Курс уже опубликован.', 'warning')
    return redirect(url_for('teacher.course_detail', course_id=course.id))

@teacher_bp.route('/course/<int:course_id>/finish')
@login_required
def finish_course(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id:
        abort(403)
    if course.status == 'active':
        course.status = 'finished'
        db.session.commit()
        flash('Курс завершён.', 'success')
    else:
        flash('Курс не был опубликован или уже завершён.', 'warning')
    return redirect(url_for('teacher.course_detail', course_id=course.id))