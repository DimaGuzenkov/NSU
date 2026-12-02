from flask import render_template, redirect, url_for, flash, request, abort
from flask_login import login_required, current_user
from sqlalchemy import func

from models import db, Course, Enrollment, Submission, Assignment, Lesson, Student
from forms import CourseForm, EditCourseForm
from utils import update_student_progress
from . import teacher_bp


@teacher_bp.route('/course/<int:course_id>/students')
@login_required
def course_students(course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id:
        abort(403)
    enrollments = Enrollment.query.filter_by(course_id=course_id).all()
    students = [enr.student for enr in enrollments]
    # Для каждого студента соберём его прогресс
    student_data = []
    for student in students:
        submissions = Submission.query.filter_by(student_id=student.id).join(Assignment).join(Lesson).filter(Lesson.course_id == course_id).all()
        total_score = sum(s.score or 0 for s in submissions)
        total_max = sum(s.assignment.max_score for s in submissions)
        progress = (total_score / total_max * 100) if total_max > 0 else 0
        student_data.append({
            'student': student,
            'progress': progress,
            'submissions': submissions
        })
    return render_template('teacher/course_students.html', course=course, students=student_data)


@teacher_bp.route('/submissions/student/<int:student_id>/<int:course_id>')
@login_required
def student_submissions(student_id, course_id):
    if not current_user.teacher:
        abort(403)
    course = Course.query.get_or_404(course_id)
    if course.teacher_id != current_user.id:
        abort(403)

    student = Student.query.get_or_404(student_id)
    lessons = db.session.query(Lesson).filter(Lesson.course_id == course_id).order_by(Lesson.order_number).all()
    data = {}
    for lesson in lessons:
        assignments = db.session.query(Assignment).filter(Assignment.lesson_id == lesson.id).all()
        a = []
        for ass in assignments:
            a.append([ass,
                      db.session.query(func.count(Submission.id)).filter(Submission.assignment_id == ass.id,
                                                                         Submission.student_id == student_id).scalar(),
                      db.session.query(func.max(Submission.score)).filter(Submission.assignment_id == ass.id,
                                                                         Submission.student_id == student_id).scalar()])
        data[lesson.title] = a
    submissions = Submission.query.filter_by(student_id=student_id).join(Assignment).join(Lesson).filter(Lesson.course_id == course_id).all()
    return render_template('teacher/student_submissions.html', course=course, student=student, submissions=submissions, data=data)


@teacher_bp.route('/assignment_submissions/<int:student_id>/<int:assignment_id>')
@login_required
def assignment_submissions(student_id, assignment_id):
    if not current_user.teacher:
        abort(403)
    course = db.session.query(Course).join(Lesson).join(Assignment).filter(Assignment.id == assignment_id).first()
    student = Student.query.get_or_404(student_id)
    assignment = Assignment.query.get_or_404(assignment_id)
    if course.teacher_id != current_user.id:
        abort(403)

    submissions = Submission.query.filter_by(student_id=student_id, assignment_id=assignment_id).order_by(Submission.submission_date).all()
    return render_template('teacher/assignment_submissions.html', submissions=submissions, student=student, assignment=assignment)


@teacher_bp.route('/grade/<int:submission_id>', methods=['GET', 'POST'])
@login_required
def grade_submission(submission_id):
    if not current_user.teacher:
        abort(403)
    submission = Submission.query.get_or_404(submission_id)
    assignment = submission.assignment
    course = assignment.lesson.course

    if course.teacher_id != current_user.id:
        abort(403)

    if submission.status == "submitted":
        submission.status = "chacking"
        db.session.commit()

    if request.method == 'POST':
        score = request.form.get('score', type=int)
        comment = request.form.get('comment')
        if score is not None and 0 <= score <= assignment.max_score:
            submission.score = score
            submission.comment = comment
            submission.teacher_id = current_user.id
            submission.status = "graded"
            db.session.commit()

            update_student_progress(submission.student_id, course.id)
            flash('Оценка сохранена', 'success')
        else:
            flash('Неверный балл', 'danger')
        return redirect(url_for('teacher.assignment_submissions', student_id=submission.student_id, assignment_id=assignment.id))
    return render_template('teacher/grade_submission.html', submission=submission, assignment=assignment)