from datetime import datetime

from flask import Blueprint, render_template, abort, flash, redirect, url_for, request
from flask_login import login_required, current_user
from sqlalchemy import func

from forms import SubmitAssignmentForm, RatingForm
from models import Course, Enrollment, db, Assignment, Lesson, Submission, Certificate, SubmissionFile, File, \
    CourseRating
from utils import delete_files, create_files, is_assignment_expired

student_bp = Blueprint('student', __name__, url_prefix='/student')


def student_check():
    if not current_user.student:
        abort(403)


@student_bp.route('/dashboard')
@login_required
def dashboard():
    student_check()

    enrolled_courses = db.session.query(Course).join(Enrollment).filter(Enrollment.student_id == current_user.id).all()
    enrolled_ids = [c.id for c in enrolled_courses]
    available_courses = Course.query.filter(~Course.id.in_(enrolled_ids), Course.status == 'planned').all()
    return render_template('student/dashboard.html',
                           enrolled_courses=enrolled_courses,
                           available_courses=available_courses)


@student_bp.route('/course/<int:course_id>')
@login_required
def course_detail(course_id):
    student_check()

    course = Course.query.get_or_404(course_id)
    is_enrolled = Enrollment.query.filter_by(student_id=current_user.id, course_id=course_id).first()
    rating_given = False
    user_rating = None
    if current_user.student:
        rating = CourseRating.query.filter_by(student_id=current_user.id, course_id=course_id).first()
        if rating:
            rating_given = True
            user_rating = rating
    avg_rating = db.session.query(func.avg(CourseRating.rating)).filter(
        CourseRating.course_id == course_id).scalar() or 0
    return render_template('student/course_detail.html', course=course, is_enrolled=is_enrolled,
                           rating_given=rating_given, user_rating=user_rating, avg_rating=round(avg_rating, 1))


@student_bp.route('/enroll/<int:course_id>')
@login_required
def enroll(course_id):
    student_check()

    existing = Enrollment.query.filter_by(student_id=current_user.id, course_id=course_id).first()
    if existing:
        flash('Вы уже записаны на этот курс.', 'warning')
        return redirect(url_for('student.course_detail', course_id=course_id))
    course = Course.query.get_or_404(course_id)
    if course.status != "planned":
        flash('Курс не доступен для записи', 'danger')
        return redirect(url_for('student.course_detail', course_id=course_id))
    enroll_count = Enrollment.query.filter_by(course_id=course_id).count()
    if course.max_students and enroll_count >= course.max_students:
        flash('Курс полностью заполнен.', 'danger')
        return redirect(url_for('student.course_detail', course_id=course_id))
    enrollment = Enrollment(student_id=current_user.id, course_id=course_id)
    db.session.add(enrollment)
    db.session.commit()
    flash('Вы успешно записались на курс!', 'success')
    return redirect(url_for('student.course_detail', course_id=course_id))


@student_bp.route('/course/<int:course_id>/assignments')
@login_required
def course_assignments(course_id):
    student_check()

    enrollment = Enrollment.query.filter_by(student_id=current_user.id, course_id=course_id).first()
    if not enrollment:
        abort(403)

    lessons = db.session.query(Lesson).filter(Lesson.course_id == course_id).order_by(Lesson.order_number).all()
    assignments_by_lesson = {
        lesson.title: db.session.query(Assignment).filter(Assignment.lesson_id == lesson.id).all()
        for lesson in lessons
    }

    now = datetime.now()

    # Все ответы студента на задания этого курса
    submissions = (
        Submission.query
        .filter_by(student_id=current_user.id)
        .join(Assignment)
        .join(Lesson)
        .filter(Lesson.course_id == course_id)
        .all()
    )

    # Группируем ответы по assignment_id
    submissions_by_assign = {}
    for sub in submissions:
        submissions_by_assign.setdefault(sub.assignment_id, []).append(sub)

    return render_template(
        'student/assignments.html',
        course_id=course_id,
        assignments_by_lesson=assignments_by_lesson,
        submissions_by_assign=submissions_by_assign,
        now=now
    )

@student_bp.route('/submission/<int:submission_id>/view')
@login_required
def view_submission(submission_id):
    submission = Submission.query.get_or_404(submission_id)
    if submission.student_id != current_user.id:
        abort(403)

    assignment = submission.assignment

    # Все ответы текущего студента на это задание
    all_student_subs = Submission.query.filter_by(
        student_id=current_user.id,
        assignment_id=assignment.id
    ).all()

    # Максимальная оценка среди оценённых ответов
    best_score = max(
        (sub.score for sub in all_student_subs if sub.score is not None),
        default=None
    )

    return render_template(
        'student/view_submission.html',
        submission=submission,
        assignment=assignment,
        all_submissions=all_student_subs,   # на всякий случай, если понадобится
        best_score=best_score,
        is_assignment_expired=is_assignment_expired(assignment.id)
    )

@student_bp.route('/submit/create/<int:assignment_id>', methods=['GET', 'POST'])
@login_required
def submit_assignment(assignment_id):
    student_check()

    assignment = Assignment.query.get_or_404(assignment_id)
    course_id = db.session.query(Lesson.course_id).join(Assignment).filter(
        Assignment.id == assignment_id).scalar()
    enrollment = Enrollment.query.filter_by(student_id=current_user.id, course_id=course_id).first()
    if not enrollment:
        abort(403)

    form = SubmitAssignmentForm()

    if form.validate_on_submit():
        submission = Submission(
            assignment_id=assignment_id,
            student_id=current_user.id,
            answer_text=form.answer_text.data,
            submission_date=datetime.utcnow()
        )
        db.session.add(submission)
        db.session.commit()

        files = create_files(request.files.getlist('files'))
        for file in files:
            submission_file = SubmissionFile(file_id=file.id, submission_id=submission.id)
            db.session.add(submission_file)

        db.session.commit()
        flash('Ответ сохранён', 'success')
        return redirect(url_for('student.course_assignments', course_id=course_id))

    return render_template('student/submit_assignment.html', form=form, assignment=assignment)


@student_bp.route('/submit/edit/<int:submission_id>', methods=['GET', 'POST'])
@login_required
def edit_submission(submission_id):
    student_check()

    submission = Submission.query.get_or_404(submission_id)
    if submission.student_id != current_user.id:
        abort(403)

    # 1. Проверка дедлайна
    if is_assignment_expired(submission.assignment_id):
        flash('Дедлайн задания прошёл, редактирование невозможно.', 'danger')
        return redirect(url_for('student.course_assignments',
                                course_id=submission.assignment.lesson.course_id))

    # 2. Проверка статуса (нельзя редактировать проверенные или на проверке)
    if submission.status not in ['draft', 'submitted']:
        flash('Этот ответ уже проверен или находится на проверке, редактирование невозможно.', 'danger')
        return redirect(url_for('student.course_assignments',
                                course_id=submission.assignment.lesson.course_id))

    form = SubmitAssignmentForm()

    if form.validate_on_submit():
        # Обновляем текст и дату
        submission.answer_text = form.answer_text.data
        submission.submission_date = datetime.now()
        submission.status = 'submitted'   # важно: переводим в отправленное состояние
        db.session.commit()

        # Удаление отмеченных файлов
        delete_file_ids = request.form.getlist('delete_files')
        if delete_file_ids:
            for file_id in delete_file_ids:
                sf = SubmissionFile.query.filter_by(submission_id=submission.id, file_id=file_id).first()
                if sf:
                    db.session.delete(sf)
            db.session.commit()

        # Добавление новых файлов
        new_files = create_files(request.files.getlist('files'))
        for file in new_files:
            submission_file = SubmissionFile(file_id=file.id, submission_id=submission.id)
            db.session.add(submission_file)
        db.session.commit()

        flash('Ответ обновлён.', 'success')
        return redirect(url_for('student.course_assignments',
                                course_id=submission.assignment.lesson.course_id))

    # GET: предзаполняем форму
    form.answer_text.data = submission.answer_text
    existing_files = File.query.join(SubmissionFile).filter(SubmissionFile.submission_id == submission.id).all()
    return render_template('student/submit_assignment.html',
                           form=form,
                           assignment=submission.assignment,
                           existing_files=existing_files)


@student_bp.route('/certificates')
@login_required
def certificates():
    if not current_user.student:
        abort(403)
    certs = Certificate.query.filter_by(student_id=current_user.id).all()
    return render_template('student/certificates.html', certificates=certs)


@student_bp.route('/rate_course/<int:course_id>', methods=['GET', 'POST'])
@login_required
def rate_course(course_id):
    if not current_user.student:
        abort(403)
    course = Course.query.get_or_404(course_id)
    enrollment = Enrollment.query.filter_by(student_id=current_user.id, course_id=course_id).first()
    if not enrollment:
        flash('Вы не записаны на этот курс', 'danger')
        return redirect(url_for('student.dashboard'))

    existing = CourseRating.query.filter_by(student_id=current_user.id, course_id=course_id).first()
    form = RatingForm()
    if form.validate_on_submit():
        if existing:
            existing.rating = form.rating.data
            existing.comment = form.comment.data
            existing.rating_date = datetime.utcnow()
        else:
            rating = CourseRating(
                student_id=current_user.id,
                course_id=course_id,
                rating=form.rating.data,
                comment=form.comment.data
            )
            db.session.add(rating)
        db.session.commit()
        flash('Спасибо за оценку!', 'success')
        return redirect(url_for('student.course_detail', course_id=course_id))

    return render_template('student/rate_course.html', form=form, course=course, existing=existing)


@student_bp.route('/course/<int:course_id>/ratings')
@login_required
def get_ratings(course_id):
    course = Course.query.get_or_404(course_id)
    ratings = CourseRating.query.filter_by(course_id=course_id).order_by(CourseRating.rating_date.desc()).all()
    avg_rating = db.session.query(func.avg(CourseRating.rating)).filter(CourseRating.course_id == course_id).scalar() or 0
    return render_template('student/course_ratings.html',
                           course=course,
                           ratings=ratings,
                           avg_rating=round(avg_rating, 1))