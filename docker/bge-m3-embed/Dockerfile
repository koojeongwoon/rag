FROM python:3.11-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1

# ⬇️ 핵심: 필수 런타임 라이브러리 추가
RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends \
        curl ca-certificates build-essential libgomp1; \
    if apt-cache show libopenblas0 >/dev/null 2>&1; then \
        apt-get install -y --no-install-recommends libopenblas0; \
    else \
        apt-get install -y --no-install-recommends libopenblas0-openmp || \
        apt-get install -y --no-install-recommends libopenblas0-pthread; \
    fi; \
    rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY requirements.txt .
RUN pip install --upgrade pip && pip install -r requirements.txt

COPY app.py .
ENV HF_HOME=/models

EXPOSE 8001
# 워커 1개(메모리 아껴서 초기 크래시 방지)
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "8001", "--workers", "1"]