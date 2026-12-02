from app import app, db
from models import Course, Assignment
from datetime import date

with app.app_context():
    Course.query.filter(Course.start_date >= date.today(), Course.status == 'planned').update({'status': 'active'})
    Course.query.filter(Course.end_date >= date.today(), Course.status == 'active').update({'status': 'completed'})
    # Assignment.query.filter(Assignment.due_date >= date.today(), Assignment.)
    db.session.commit()