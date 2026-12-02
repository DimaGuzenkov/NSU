import random
from models import db, Task, Variable, User
from flask_login import current_user
from sympy.parsing.latex import parse_latex


def CreateExercise(exercise):
    typ = random.choice([0, 1])
    data = db.session.query(Task).get(exercise)
    variables = createVariables(data.variables.split())
    unknown = random.choice(list(variables.values()))
    variables.pop(unknown.name)
    m = []
    if typ:
        list(map(lambda x: x.generate(), list(variables.values())))
        for i in variables.values():
            m.append({'name': i.name, 'unit': i.unit, 'value': i.value})
    return {"taskName": data.taskName, "text": data.taskText, "unknown": unknown.name, "unknownUnit": unknown.unit,
            "variables": m, "taskId": data.id}, typ


def correctAns(task, Id):
    data = db.session.query(Task.variables).filter(Task.id == Id).first()[0].split()
    formula = parse_latex(data[data.index(task['unknown'])+4])
    a = {}
    for i in task["variables"]:
        a[parse_latex(i["name"])] = i["value"]
    d = formula.subs(a)
    return d


def correctForm(task, Id):
    data = db.session.query(Task.variables).filter(Task.id == Id).first()[0].split()
    return parse_latex(data[data.index(task['unknown']) + 4])


def createVariables(var):
    a = {}
    for i in range(0, len(var), 6):
        a[var[i]] = Variable(var[i], var[i+1], float(var[i+2]), float(var[i+3]), int(var[i+5]))
    return a


def checkUser():
    if current_user.is_authenticated:
        return (current_user.surname + " " + current_user.name,
                db.session.query(User.status).filter(User.email == current_user.email).first()[0])
    else:
        return ""
