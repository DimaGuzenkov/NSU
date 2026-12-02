from flask import Flask, render_template, abort, send_file
from config import Config
from models import db, Enrollment, SubmissionFile, AssignmentFile, LessonFile, File
from flask_login import LoginManager, current_user
from routes.auth import auth_bp
from routes.student import student_bp
# Импортируем teacher и admin, даже если они пусты пока
from routes.teacher import teacher_bp
# from routes.admin import admin_bp
from flask import send_from_directory

app = Flask(__name__)
app.config.from_object(Config)

db.init_app(app)

login_manager = LoginManager(app)
login_manager.login_view = 'auth.login'

@login_manager.user_loader
def load_user(user_id):
    from models import User
    return User.query.get(int(user_id))

# Регистрация blueprints
app.register_blueprint(auth_bp)
app.register_blueprint(student_bp)
app.register_blueprint(teacher_bp)
# app.register_blueprint(admin_bp)

@app.route('/')
def index():
    # Для главной страницы покажем несколько курсов
    from models import Course
    popular_courses = Course.query.limit(3).all()
    return render_template('index.html', popular_courses=popular_courses)

# Заглушки для teacher и admin, чтобы избежать ошибок импорта
# Создайте файлы routes/teacher.py и routes/admin.py с пустыми blueprints
# Например, routes/teacher.py:
"""
from flask import Blueprint
teacher_bp = Blueprint('teacher', __name__, url_prefix='/teacher')
@teacher_bp.route('/dashboard')
def dashboard():
    return "Teacher dashboard"
"""
# Аналогично admin.

@app.route('/uploads/<path:filename>')
def uploaded_file(filename):
    return send_from_directory(app.config['UPLOAD_FOLDER'], filename)


@app.route('/download/<int:file_id>')
def download_file(file_id):
    file_record = File.query.get_or_404(file_id)

    # Проверка прав: кто может скачать файл?
    # 1. Если файл прикреплён к уроку – только учитель этого курса или студент, записанный на курс
    # 2. Если к заданию – аналогично
    # 3. Если к решению – только учитель, проверяющий это решение, или студент, который сдал
    has_access = False

    # Проверка через связи
    lesson_file = LessonFile.query.filter_by(file_id=file_id).first()
    if lesson_file:
        lesson = lesson_file.lesson
        course = lesson.course
        if current_user.is_authenticated and (current_user.id == course.teacher_id or
                                              (current_user.student and Enrollment.query.filter_by(
                                                  student_id=current_user.id, course_id=course.id).first())):
            has_access = True

    if not has_access:
        assignment_file = AssignmentFile.query.filter_by(file_id=file_id).first()
        if assignment_file:
            assignment = assignment_file.assignment
            course = assignment.lesson.course
            if current_user.is_authenticated and (current_user.id == course.teacher_id or
                                                  (current_user.student and Enrollment.query.filter_by(
                                                      student_id=current_user.id, course_id=course.id).first())):
                has_access = True

    if not has_access:
        submission_file = SubmissionFile.query.filter_by(file_id=file_id).first()
        if submission_file:
            submission = submission_file.submission
            course = submission.assignment.lesson.course
            if current_user.is_authenticated and (
                    current_user.id == course.teacher_id or current_user.id == submission.student_id):
                has_access = True

    if not has_access:
        abort(403)

    return send_file(file_record.file_path, as_attachment=True, download_name=file_record.file_name)

if __name__ == '__main__':
    with app.app_context():
        db.create_all()  # создаст таблицы, если их нет
    app.run(debug=True)