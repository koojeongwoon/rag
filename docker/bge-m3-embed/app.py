import os
import base64
import numpy as np
from typing import List, Optional
from fastapi import FastAPI, Depends, HTTPException, status, Header, Request
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer

# ---- Basic Auth (admin/user 공통) ------------------------------------------
ADMIN_USER = os.getenv("RAG_ADMIN_USERNAME", "admin")
ADMIN_PASS = os.getenv("RAG_ADMIN_PASSWORD", "admin123")
USER_USER  = os.getenv("RAG_USER_USERNAME", "user")
USER_PASS  = os.getenv("RAG_USER_PASSWORD", "user123")

def require_auth(authorization: Optional[str] = Header(None)):
    if not authorization or not authorization.startswith("Basic "):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Unauthorized")
    try:
        decoded = base64.b64decode(authorization.split(" ", 1)[1]).decode("utf-8")
        username, password = decoded.split(":", 1)
    except Exception:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid auth header")

    if (username, password) in [(ADMIN_USER, ADMIN_PASS), (USER_USER, USER_PASS)]:
        return True
    raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid credentials")

# ---- Model -----------------------------------------------------------------
MODEL_NAME = os.getenv("MODEL_NAME", "BAAI/bge-m3")
_model: SentenceTransformer = SentenceTransformer(MODEL_NAME)  # dense 임베딩

# ---- FastAPI ---------------------------------------------------------------
app = FastAPI(title="BGE-M3 Embedding (OpenAI-compatible)")

class EmbeddingReq(BaseModel):
    model: Optional[str] = None
    input: List[str] | str

class EmbeddingData(BaseModel):
    embedding: List[float]
    index: int

class EmbeddingResp(BaseModel):
    data: List[EmbeddingData]
    model: str

@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL_NAME}

@app.post("/v1/embeddings", response_model=EmbeddingResp)
def embeddings(req: EmbeddingReq, _=Depends(require_auth)):
    # OpenAI 호환: input이 str 또는 리스트
    texts = req.input if isinstance(req.input, list) else [req.input]
    # BGE 시리즈 권장 프롬프트(영어/중국어). 한국어는 무프롬프트로도 무난
    # texts = [f"Represent this sentence for searching relevant passages: {t}" for t in texts]
    vectors = _model.encode(texts, normalize_embeddings=True)  # L2 normalize
    if isinstance(vectors, np.ndarray):
        vectors = vectors.tolist()
    data = [EmbeddingData(embedding=vectors[i], index=i) for i in range(len(texts))]
    return EmbeddingResp(data=data, model=req.model or MODEL_NAME)