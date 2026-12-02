from flask_sqlalchemy import SQLAlchemy
from flask_login import UserMixin
from datetime import datetime

db = SQLAlchemy()


class User(UserMixin, db.Model):
    __tablename__ = 'users'
    id = db.Column(db.Integer, primary_key=True)
    last_name = db.Column(db.String(100), nullable=False)
    first_name = db.Column(db.String(100), nullable=False)
    email = db.Column(db.String(255), unique=True, nullable=False)
    password_hash = db.Column(db.String(255), nullable=False)

    # отношения (backref)
    student = db.relationship('Student', backref='user', uselist=False, cascade='all, delete-orphan')
    teacher = db.relationship('Teacher', backref='user', uselist=False, cascade='all, delete-orphan')


class Student(db.Model):
    __tablename__ = 'students'
    id = db.Column(db.Integer, db.ForeignKey('users.id'), primary_key=True)
    grade = db.Column(db.Integer)
    birthday = db.Column(db.Date, nullable=False)

    # связи
    enrollments = db.relationship('Enrollment', backref='student', cascade='all, delete-orphan')
    submissions = db.relationship('Submission', backref='student', cascade='all, delete-orphan')
    certificates = db.relationship('Certificate', backref='student', cascade='all, delete-orphan')
    ratings = db.relationship('CourseRating', backref='student', cascade='all, delete-orphan')


class Teacher(db.Model):
    __tablename__ = 'teachers'
    id = db.Column(db.Integer, db.ForeignKey('users.id'), primary_key=True)

    courses = db.relationship('Course', backref='teacher', cascade='all, delete-orphan')
    graded_submissions = db.relationship('Submission', backref='teacher', foreign_keys='Submission.teacher_id')


class Course(db.Model):
    __tablename__ = 'courses'
    id = db.Column(db.Integer, primary_key=True)
    title = db.Column(db.String(255), nullable=False)
    subject = db.Column(db.String(255), nullable=False)
    max_students = db.Column(db.Integer, nullable=False)
    difficulty_level = db.Column(db.String(50), nullable=False)
    start_date = db.Column(db.Date, nullable=False)
    end_date = db.Column(db.Date, nullable=False)
    rating = db.Column(db.Numeric(3, 2), default=None)
    teacher_id = db.Column(db.Integer, db.ForeignKey('teachers.id'), nullable=False)
    description = db.Column(db.Text, nullable=False)
    status = db.Column(db.String(20), nullable=False, default='draft')
    total_max_score = db.Column(db.Integer, default=0, nullable=False)

    lessons = db.relationship('Lesson', backref='course', cascade='all, delete-orphan')
    enrollments = db.relationship('Enrollment', backref='course', cascade='all, delete-orphan')
    ratings_list = db.relationship('CourseRating', backref='course', cascade='all, delete-orphan')
    certificates = db.relationship('Certificate', backref='course', cascade='all, delete-orphan')


class Lesson(db.Model):
    __tablename__ = 'lessons'
    id = db.Column(db.Integer, primary_key=True)
    title = db.Column(db.String(255), nullable=False)
    duration = db.Column(db.Integer)
    order_number = db.Column(db.Integer, nullable=False)
    course_id = db.Column(db.Integer, db.ForeignKey('courses.id'), nullable=False)

    assignments = db.relationship('Assignment', backref='lesson', cascade='all, delete-orphan')
    files = db.relationship('LessonFile', backref='lesson', cascade='all, delete-orphan')


class Assignment(db.Model):
    __tablename__ = 'assignments'
    id = db.Column(db.Integer, primary_key=True)
    max_score = db.Column(db.Integer, nullable=False)
    due_date = db.Column(db.DateTime, nullable=False)
    title = db.Column(db.String(255), nullable=False)
    description = db.Column(db.Text, nullable=False)
    lesson_id = db.Column(db.Integer, db.ForeignKey('lessons.id'), nullable=False)

    submissions = db.relationship('Submission', backref='assignment', cascade='all, delete-orphan')
    files = db.relationship('AssignmentFile', backref='assignment', cascade='all, delete-orphan')


class Submission(db.Model):
    __tablename__ = 'submissions'
    id = db.Column(db.Integer, primary_key=True)
    answer_text = db.Column(db.Text)
    score = db.Column(db.Integer, default=None)
    submission_date = db.Column(db.DateTime, default=datetime.utcnow)
    student_id = db.Column(db.Integer, db.ForeignKey('students.id'), nullable=False)
    teacher_id = db.Column(db.Integer, db.ForeignKey('teachers.id'), default=None)
    assignment_id = db.Column(db.Integer, db.ForeignKey('assignments.id'), nullable=False)
    comment = db.Column(db.Text)
    status = db.Column(db.String(20), nullable=False, default='submitted')

    files = db.relationship('SubmissionFile', backref='submission', cascade='all, delete-orphan')


class Enrollment(db.Model):
    __tablename__ = 'enrollments'
    student_id = db.Column(db.Integer, db.ForeignKey('students.id'), primary_key=True)
    course_id = db.Column(db.Integer, db.ForeignKey('courses.id'), primary_key=True)
    enrollment_date = db.Column(db.DateTime, default=datetime.utcnow)
    progress_percent = db.Column(db.Integer, default=0, nullable=False)
    status = db.Column(db.String(20), default='active', nullable=False)


class Certificate(db.Model):
    __tablename__ = 'certificates'
    id = db.Column(db.Integer, primary_key=True)
    final_score = db.Column(db.Numeric(5, 2), nullable=False)
    completion_date = db.Column(db.Date, nullable=False)
    student_id = db.Column(db.Integer, db.ForeignKey('students.id'), nullable=False)
    course_id = db.Column(db.Integer, db.ForeignKey('courses.id'), nullable=False)
    __table_args__ = (db.UniqueConstraint('student_id', 'course_id', name='unique_student_course'),)


class CourseRating(db.Model):
    __tablename__ = 'course_ratings'
    student_id = db.Column(db.Integer, db.ForeignKey('students.id'), primary_key=True)
    course_id = db.Column(db.Integer, db.ForeignKey('courses.id'), primary_key=True)
    rating_date = db.Column(db.DateTime, default=datetime.utcnow)
    rating = db.Column(db.Integer, nullable=False)
    comment = db.Column(db.Text)


class File(db.Model):
    __tablename__ = 'files'
    id = db.Column(db.Integer, primary_key=True)
    file_path = db.Column(db.String(512), unique=True, nullable=False)
    file_type = db.Column(db.String(50), nullable=False)
    file_name = db.Column(db.String(250), nullable=False)

    lesson_files = db.relationship('LessonFile', backref='file', cascade='all, delete-orphan', passive_deletes=True)
    assignment_files = db.relationship('AssignmentFile', backref='file', cascade='all, delete-orphan',
                                       passive_deletes=True)
    submission_files = db.relationship('SubmissionFile', backref='file', cascade='all, delete-orphan',
                                       passive_deletes=True)


class LessonFile(db.Model):
    __tablename__ = 'lesson_files'
    file_id = db.Column(db.Integer, db.ForeignKey('files.id', ondelete='CASCADE'), primary_key=True)
    lesson_id = db.Column(db.Integer, db.ForeignKey('lessons.id'), primary_key=True)


class AssignmentFile(db.Model):
    __tablename__ = 'assignment_files'
    file_id = db.Column(db.Integer, db.ForeignKey('files.id', ondelete='CASCADE'), primary_key=True)
    assignment_id = db.Column(db.Integer, db.ForeignKey('assignments.id'), primary_key=True)


class SubmissionFile(db.Model):
    __tablename__ = 'submission_files'
    file_id = db.Column(db.Integer, db.ForeignKey('files.id', ondelete='CASCADE'), primary_key=True)
    submission_id = db.Column(db.Integer, db.ForeignKey('submissions.id'), primary_key=True)
