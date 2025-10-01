import os
import base64
from typing import List, Optional
from fastapi import FastAPI, Depends, HTTPException, status, Header
from pydantic import BaseModel

# Basic Auth 재사용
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

# docker/bge-reranker/app.py (핵심만)
from FlagEmbedding import FlagReranker

MODEL_NAME = os.getenv("MODEL_NAME", "BAAI/bge-reranker-v2-m3")
_reranker = FlagReranker(MODEL_NAME, use_fp16=False)  # CPU

app = FastAPI(title="BGE-M3 Reranker")

class RerankReq(BaseModel):
    query: str
    documents: List[str]
    top_k: Optional[int] = None  # 미지정 시 전체

class RerankItem(BaseModel):
    index: int
    score: float
    text: str

class RerankResp(BaseModel):
    results: List[RerankItem]
    model: str

@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL_NAME}

@app.post("/rerank", response_model=RerankResp)
def rerank(req: RerankReq, _=Depends(require_auth)):
    scores = _reranker.compute_score([(req.query, d) for d in req.documents])  # 리스트 길이 = 문서 수
    indexed = list(enumerate(scores))
    indexed.sort(key=lambda x: x[1], reverse=True)
    if req.top_k is not None:
        indexed = indexed[:req.top_k]
    results = [RerankItem(index=i, score=float(s), text=req.documents[i]) for i, s in indexed]
    return RerankResp(results=results, model=MODEL_NAME)