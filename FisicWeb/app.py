from init import app
from flask import render_template, request, session, redirect
from flask_login import login_user, login_required, current_user, logout_user
from flask_socketio import SocketIO, emit
from werkzeug.security import generate_password_hash
from models import User, Section, db, Task
from utils import CreateExercise, correctAns, checkUser, correctForm
from sqlalchemy.exc import IntegrityError
from sympy import solve, sympify, Eq, Symbol
from sympy.parsing.latex import parse_latex
from sympy.printing import latex


socketio = SocketIO(app)
db.create_all()


@app.route('/', methods=['GET', 'POST'])
def form():
    return render_template('Choice-of-exercise.html',
                           user=checkUser())


@socketio.on("sendSections")
def sendSections():
    data = db.session.query(Section).all()
    a = []
    for i in data:
        a.append((i.id, i.sectionName))
    return emit("outputOfSections", a)


@app.route('/signUp', methods=["GET", "POST"])
def signUp():
    if request.method == "POST":
        user = User(name=request.form.get("name"),
                    surname=request.form.get("surname"),
                    status=request.form.get("status"),
                    email=request.form.get("email"),
                    password_hash=generate_password_hash(request.form.get("password")))
        db.session.add(user)
        db.session.commit()
        return redirect("/")
    admin = bool(request.args.get("id"))
    return render_template("Sign-up.html",
                           href="/",
                           admin=admin)


@app.route('/login', methods=["GET", "POST"])
def login():
    message = True
    if request.method == "POST":
        email = request.form.get("email")
        password = request.form.get("password")
        user = db.session.query(User).filter(User.email == email).first()
        if request.form.get("remember"):
            remember = True
        else:
            remember = False
        if user and user.checkPass(password):
            login_user(user, remember=remember)
            return redirect("/")
        else:
            message = False
    return render_template("Login.html",
                           message=message,
                           href="/")


@socketio.on("checkEmail")
def checkEmail(email):
    check = db.session.query(User).filter(User.email == email).count() == 0
    emit("checkEmail", check)


@app.route("/taskSection", methods=["GET", "POST"])
def taskSections():
    section = request.args.get("ids")
    session['ids'] = section
    return render_template("Task-list.html",
                           section=db.session.query(Section).get(section).sectionName,
                           user=checkUser(),
                           href="/")


@socketio.on("sendTasks")
def sendTasks():
    data = db.session.query(Task).join("sections").filter(Section.id == session["ids"]).order_by(Task.taskName).all()
    a = []
    for i in data:
        a.append((i.grade, i.taskName, i.id))
    emit("outputOfTasks", a)


@app.route('/sendExercise', methods=["GET", "POST"])
def sendExercise():
    if "task" not in session:
        session["task"] = {}
    taskId = request.args.get("idt")
    IsNew = request.args.get("new")
    if IsNew:
        session["task"].pop(taskId)
        session.modified = True
        return redirect(request.path+'?idt='+taskId)
    if taskId in session["task"]:
        output = session["task"][taskId][0]
        typ = session["task"][taskId][1]
    else:
        output, typ = CreateExercise(taskId)
        session["task"].update({taskId: [output, typ]})
        session.modified = True
    ids = db.session.query(Task).get(taskId).sections[0].id
    return render_template("Exercise.html", **output,
                           user=checkUser(),
                           href="taskSection?ids="+str(ids),
                           type=typ)


@socketio.on('Examination')
def Examination(answer, taskId):
    if session["task"].get(taskId)[1]:
        conclusion = (abs(float(answer) - float(correctAns(session["task"].get(taskId)[0], taskId))) <= 0.005)
    else:
        conclusion = parse_latex(answer).equals(correctForm(session["task"].get(taskId)[0], taskId))
    emit("examination", conclusion)


@app.route("/logout", methods=["GET", "POST"])
def logout():
    logout_user()
    return redirect("/")


@app.route("/personal2", methods=["GET", "POST"])
@login_required
def student():
    return render_template("Personal-2-list.html",
                           username=current_user.surname + " " + current_user.name,
                           href="/")


@app.route("/personal1", methods=["GET", "POST"])
@login_required
def teacher():
    return render_template("Personal-1-list.html",
                           username=current_user.surname + " " + current_user.name,
                           href="/")


@app.route("/personal0", methods=["GET", "POST"])
@login_required
def admin():
    if request.method == "POST":
        section = Section(sectionName=request.form.get("newSec"))
        try:
            db.session.add(section)
            db.session.commit()
        except IntegrityError:
            db.session.rollback()
    sec = db.session.query(Section).order_by(Section.sectionName).all()
    task = db.session.query(Task).order_by(Task.taskName).all()
    a = []
    a1 = []
    for i in sec:
        a.append(i.sectionName)
    for i in task:
        a1.append((i.id, i.taskName, i.grade, i.sections[0].sectionName))
    return render_template("Personal-0-list.html",
                           user=" ",
                           username=current_user.surname + " " + current_user.name,
                           href="/",
                           tasks=a1,
                           sec=a)


@app.route("/createTask", methods=["GET", "POST"])
@login_required
def create1():
    if current_user.status == 0:
        taskId = request.args.get("idt")
        if request.method == "POST":
            if taskId:
                task = db.session.query(Task).get(taskId)
                task.taskName = request.form.get("name")
                task.taskText = request.form.get("text")
                task.grade = request.form.get("grade")
                task.variables = request.form.get("variables")[:-1]
                sec = request.form.get("section")
                task.sections[0] = db.session.query(Section).get(int(sec))
            else:
                task = Task(taskName=request.form.get("name"),
                            taskText=request.form.get("text"),
                            grade=request.form.get("grade"),
                            variables=request.form.get("variables")[:-1])
            img = request.files.get("img")
            if img:
                img.save("static/font/"+task.taskName+".jpg")
            taskId = task.id
            db.session.add(task)
            db.session.commit()
        else:
            if not taskId:
                taskId = ""
        sec = db.session.query(Section).all()
        s = []
        for i in sec:
            s.append((i.id, i.sectionName))
        return render_template("Create-task.html",
                               user=" ",
                               href="personal0",
                               id=taskId,
                               sec=s)
    else:
        redirect("/")


@socketio.on("edit")
def editTask(taskId):
    task = db.session.query(Task).get(int(taskId))
    a = {"name": task.taskName,
         "text": task.taskText,
         "grade": task.grade,
         "variables": task.variables,
         "sec": task.sections[0].id}
    emit("editTask", a)


@socketio.on("checkTask")
def checkTask(name, text):
    check = db.session.query(Task).filter(Task.taskName == name or Task.taskText == text).count() == 0
    emit("checkTask", check)


@socketio.on("many")
def manyTasks(vars, un, form):
    e = parse_latex(form)
    un = parse_latex(un)
    a = {}
    for i in vars:
        if str(parse_latex(i)) in form:
            try:
                a.update({i: latex(solve(Eq(e, un), parse_latex(i))[0])})
            except:
                a.update({i: "!"})
    emit("many", a)


if __name__ == "__main__":
    app.run(debug=True)
