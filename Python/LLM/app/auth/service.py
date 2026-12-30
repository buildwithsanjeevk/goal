from sqlalchemy.orm import Session
from sqlalchemy.exc import IntegrityError

from app.database.models import User
from app.core.security import hash_password, verify_password

def authenticate_user(
    db: Session,
    email: str, 
    password: str
) -> User:
    user = db.query(User).filter(User.email == email).first()
    if not user:
        return None
    if not verify_password(password, user.password_hash):
        return None
    return user

def register_user(db: Session, email: str, password: str) -> User:
    # check if the email is already registered
    existing_user = (
        db.query(User).filter(User.email == email).first()
    )
    if existing_user:
        return None  # Email already registered

    # hash the password and create a new user
    hashed_password = hash_password(password)
    
    # create new user
    new_user = User(email=email, password_hash=hashed_password)
    try:
        db.add(new_user)
        db.commit()
        db.refresh(new_user)

        return new_user
    except IntegrityError:
        db.rollback()
        return None