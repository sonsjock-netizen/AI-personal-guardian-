import os
import secrets
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel
from openai import OpenAI

app = FastAPI(title="Bee AI Backend")

API_KEY = os.getenv("OPENAI_API_KEY")
BEE_TOKEN = os.getenv("BEE_APP_TOKEN")

client = OpenAI(api_key=API_KEY) if API_KEY else None

class ChatRequest(BaseModel):
    message: str

@app.get("/")
def health():
    return {"assistant": "Bee", "status": "online"}

@app.post("/chat")
def chat(data: ChatRequest, authorization: str = Header(default="")):
    if not BEE_TOKEN or not secrets.compare_digest(
        authorization, f"Bearer {BEE_TOKEN}"
    ):
        raise HTTPException(status_code=401, detail="Unauthorized")

    if not client:
        raise HTTPException(status_code=503, detail="AI service not configured")

    if not data.message.strip() or len(data.message) > 4000:
        raise HTTPException(status_code=400, detail="Invalid message")

    try:
        response = client.responses.create(
            model="gpt-4.1-mini",
            instructions=(
                "You are Bee, a friendly and helpful AI personal guardian. "
                "Answer clearly and naturally. Never claim to monitor a phone "
                "or perform an action unless it has actually been performed."
            ),
            input=data.message
        )
        return {"assistant": "Bee", "reply": response.output_text}
    except Exception:
        raise HTTPException(status_code=502, detail="AI request failed")
