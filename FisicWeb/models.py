from init import db, login_manager
from flask_login import UserMixin
from werkzeug.security import generate_password_hash, check_password_hash
import random


@login_manager.user_loader
def loadUser(userid):
    return db.session.query(User).get(userid)


class User(db.Model, UserMixin):
    __tablename__ = "users"
    id = db.Column(db.Integer(), primary_key=True)
    name = db.Column(db.String(30), nullable=False)
    surname = db.Column(db.String(40), nullable=False)
    status = db.Column(db.Integer(), nullable=False)
    email = db.Column(db.String(60), unique=True, nullable=False)
    password_hash = db.Column(db.String(120), nullable=False)
    # some = db.Column(db.String(120))

    def __init__(self, name, surname, status, email, password_hash):
        self.name = name
        self.surname = surname
        self.status = status
        self.email = email
        self.password_hash = password_hash

    def setPass(self, password):
        self.password_hash = generate_password_hash(password)

    def checkPass(self, password):
        return check_password_hash(self.password_hash, password)


section_tasks = db.Table("section_tasks",
                         db.Column("section_id", db.Integer, db.ForeignKey("sections.id")),
                         db.Column("task_id", db.Integer, db.ForeignKey("tasks.id"))
                         )


class Section(db.Model):
    __tablename__ = "sections"
    id = db.Column(db.Integer(), primary_key=True)
    sectionName = db.Column(db.String(120), unique=True)

    def __int__(self, sectionName):
        self.sectionName = sectionName


class Task(db.Model):
    __tablename__ = "tasks"
    id = db.Column(db.Integer(), primary_key=True)
    taskName = db.Column(db.String(60), unique=True)
    grade = db.Column(db.Integer())
    taskText = db.Column(db.String(2000), unique=True)
    variables = db.Column(db.String(400))
    sections = db.relationship("Section", secondary=section_tasks, backref="tasks")

    def __init__(self, taskName, grade, taskText, variables):
        self.taskName = taskName
        self.grade = grade
        self.taskText = taskText
        self.variables = variables


class Variable:

    def __init__(self, name, unit, min1, max1, prec):
        self.value = None
        self.name = name
        self.unit = unit
        self.min = min1
        self.max = max1
        self.prec = prec

    def generate(self):
        a = random.uniform(self.min, self.max)
        a = round(a/0.05)*0.05
        a = round(a, self.prec)
        self.value = a
