from datetime import date, datetime

from flask_wtf import FlaskForm
from wtforms import StringField, PasswordField, DateField, SelectField, SubmitField, IntegerField, TextAreaField, \
    DateTimeField
from wtforms.validators import DataRequired, Email, Length, EqualTo, NumberRange, Optional, ValidationError
from flask_wtf.file import FileField, FileAllowed


def validate_start(form):
    start = form.start_date.data
    if start and start < date.today():
        raise ValidationError('Дата не может быть раньше сегодняшнего дня.')


def validate_end(form):
    start = form.start_date.data
    end = form.end_date.data
    if start and end:
        if end <= start:
            raise ValidationError('Дата окончания должна быть позже даты начала.')


class RegistrationForm(FlaskForm):
    last_name = StringField('Фамилия', validators=[DataRequired(), Length(max=100)])
    first_name = StringField('Имя', validators=[DataRequired(), Length(max=100)])
    email = StringField('Email', validators=[DataRequired(), Email()])
    password = PasswordField('Пароль', validators=[DataRequired(), Length(min=6)])
    confirm_password = PasswordField('Подтвердите пароль', validators=[DataRequired(), EqualTo('password')])
    birthday = DateField('Дата рождения', validators=[DataRequired()])
    role = SelectField('Регистрация как', choices=[('student', 'Студент'), ('teacher', 'Преподаватель')], validators=[DataRequired()])
    submit = SubmitField('Зарегистрироваться')

class LoginForm(FlaskForm):
    email = StringField('Email', validators=[DataRequired(), Email()])
    password = PasswordField('Пароль', validators=[DataRequired()])
    submit = SubmitField('Войти')

class CourseForm(FlaskForm):
    title = StringField('Название', validators=[DataRequired()])
    subject = StringField('Предмет', validators=[DataRequired()])
    max_students = IntegerField('Максимум студентов', validators=[DataRequired(), NumberRange(min=1)])
    difficulty_level = SelectField('Сложность', choices=[('beginner','Начинающий'),('intermediate','Средний'),('advanced','Продвинутый')])
    start_date = DateField('Дата начала', validators=[DataRequired()])
    end_date = DateField('Дата окончания', validators=[DataRequired()])
    description = TextAreaField('Описание', validators=[DataRequired()])
    submit = SubmitField('Создать курс')

    def validate_start_date(self, field):
        validate_start(self)

    def validate_end_date(self, field):
        validate_end(self)

class LessonForm(FlaskForm):
    title = StringField('Название урока', validators=[DataRequired()])
    duration = IntegerField('Длительность (мин)', validators=[Optional()])
    order_number = IntegerField('Порядковый номер', validators=[DataRequired()])
    files = FileField('Прикрепить файлы', validators=[FileAllowed(['pdf', 'jpg', 'png', 'zip', 'mp4', 'txt', 'csv'], 'Разрешены только файлы: pdf, jpg, png, zip, mp4')], render_kw={"multiple": True})
    submit = SubmitField('Сохранить урок')

class AssignmentForm(FlaskForm):
    title = StringField('Название задания', validators=[DataRequired()])
    description = TextAreaField('Описание', validators=[DataRequired()])
    max_score = IntegerField('Максимальный балл', validators=[DataRequired(), NumberRange(min=1)])
    due_date = DateTimeField('Срок сдачи (ГГГГ-ММ-ДД ЧЧ:ММ:СС)', format='%Y-%m-%d %H:%M:%S', validators=[DataRequired()])
    files = FileField('Прикрепить файлы', validators=[FileAllowed(['pdf', 'jpg', 'png', 'zip', 'mp4', 'txt', 'csv'], 'Разрешены только файлы: pdf, jpg, png, zip, mp4')], render_kw={"multiple": True})
    submit = SubmitField('Сохранить задание')

    def validate_due_date(self, field):
        due = self.due_date.data
        if due and due < datetime.now():
            raise ValidationError('Дата не может быть раньше сегодняшнего дня.')

class EditCourseForm(FlaskForm):
    title = StringField('Название', validators=[DataRequired()])
    subject = StringField('Предмет', validators=[DataRequired()])
    max_students = IntegerField('Максимум студентов', validators=[DataRequired(), NumberRange(min=1)])
    difficulty_level = SelectField('Сложность', choices=[('beginner','Начинающий'),('intermediate','Средний'),('advanced','Продвинутый')])
    start_date = DateField('Дата начала', validators=[DataRequired()])
    end_date = DateField('Дата окончания', validators=[DataRequired()], format='%Y-%m-%d')
    description = TextAreaField('Описание', validators=[DataRequired()])
    submit = SubmitField('Сохранить изменения')

    def validate_start_date(self, field):
        validate_start(self)

    def validate_end_date(self, field):
        validate_end(self)

class SubmitAssignmentForm(FlaskForm):
    answer_text = TextAreaField('Текст ответа', validators=[Optional()])
    files = FileField('Прикрепить файлы',
                      validators=[FileAllowed(['pdf', 'jpg', 'png', 'zip', 'txt', 'doc', 'docx'],
                                              'Разрешены только файлы: pdf, jpg, png, zip, txt, doc, docx')],
                      render_kw={"multiple": True})
    submit = SubmitField('Отправить')


class RatingForm(FlaskForm):
    rating = SelectField('Оценка', choices=[(1,'1'),(2,'2'),(3,'3'),(4,'4'),(5,'5')], coerce=int, validators=[DataRequired()])
    comment = TextAreaField('Комментарий')
    submit = SubmitField('Отправить оценку')
