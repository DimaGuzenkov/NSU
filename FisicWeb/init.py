import datetime
from flask import Flask
from flask_sqlalchemy import SQLAlchemy
from flask_migrate import Migrate
from flask_login import LoginManager

app = Flask(__name__)
app.permanent_session_lifetime = datetime.timedelta(minutes=10)
app.config["SECRET_KEY"] = "AlSkDjFhG2481632AreaLysecRetke!y"
app.config["SQLALCHEMY_DATABASE_URI"] = "mysql+pymysql://root:AlSkDjFhG2481632@localhost/test"
db = SQLAlchemy(app)
migrate = Migrate(app, db)
login_manager = LoginManager(app)
login_manager.login_view = "login"
