from flask import Blueprint

teacher_bp = Blueprint('teacher', __name__, url_prefix='/teacher')

# Импортируем маршруты из подмодулей
from . import courses, lessons, assignments, students