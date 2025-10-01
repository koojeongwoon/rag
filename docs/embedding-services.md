# 로컬 임베딩/리랭커 서비스 아키텍처

## 1. bge-m3 임베딩 서비스
- 배포 형식: Docker 컨테이너 (Python + FastAPI or llama.cpp wrapper).
- 모델: `BAAI/bge-m3` (1024 차원, multi-lingual, 현재는 FP16/FP32 가중치 사용).
- 런타임 옵션
  - CPU 모드: `sentence-transformers` + `onnxruntime`/`intel extension`으로 최적화.
  - GPU 모드: `torch` + `cuda` 혹은 `llama.cpp` with GGUF 변환.
- API 스펙
  - POST `/embed`
  - 요청: `{ "inputs": ["text1", "text2", ...] }`
  - 응답: `{ "embeddings": [[...1024 floats...], ...] }`
  - 에러: 표준 HTTP status + message.
- 배치 처리: 최대 32 텍스트/요청, 초당 처리량 목표 15 QPS.

## 2. bge-reranker 서비스
- 모델: `BAAI/bge-reranker-v2-m3` (Cross-Encoder, 최대 입력 길이 4096 tokens).
- API 스펙
  - POST `/rerank`
  - 요청: `{ "query": "...", "documents": [ { "id": "uuid", "text": "..." }, ... ], "top_n": 5 }`
  - 응답: `{ "results": [ { "id": "uuid", "score": 0.87 }, ... ] }`
- 성능 목표: rerank 50개 후보에 대해 150~250ms (GPU 기준).

## 3. Docker Compose 통합
```yaml
  bge-m3-embed:
    image: myregistry.local/embedding-bge-m3:latest
    ports:
      - "8001:8001"
    environment:
      - MODEL_NAME=BAAI/bge-m3
      - DEVICE=cpu

  bge-m3-reranker:
    image: myregistry.local/reranker-bge-m3:latest
    ports:
      - "8002:8002"
    environment:
      - MODEL_NAME=BAAI/bge-reranker-v2-m3
      - DEVICE=cpu
```
- 네트워크: 동일한 Docker 네트워크 내에서 Spring 애플리케이션이 `http://bge-m3-embed:8001` 등으로 호출.
- 자원 요구: CPU 8코어 이상 또는 GPU(T4 이상) 1개 권장.
- 볼륨: 모델 가중치 캐시(`/models`) 마운트.

## 4. Spring 애플리케이션 연동 계획
1. `EmbeddingClient` 구현체를 HTTP 기반으로 교체. (e.g., `RemoteEmbeddingClient`)
2. Reranker용 `RerankerClient` 추가, `RetrievalService`에서 순위 재조정.
3. 애플리케이션 설정(`application.yml`)에 임베딩/리랭커 엔드포인트 입력.
4. 헬스체크 및 재시도 로직 구성(Resilience4j).

## 5. 테스트 전략
- 서비스 기동 후 `/embed`, `/rerank`에 대한 샘플 요청으로 응답 검사.
- Spring 통합 테스트에서 WireMock 혹은 MockServer 사용해 외부 서비스 의존성 제거.
- 성능 측정: 반복 호출로 latency 산정, 캐싱 전략 검토.

## 6. Compose Credentials
- `compose.yaml` 의 `x-rag-credentials` 앵커에 테스트 계정을 정의하고 임베딩/리랭커 컨테이너에 주입했습니다.
- Spring 애플리케이션을 컨테이너로 실행할 때 동일 앵커를 재사용하면 기본 관리자/사용자 계정을 일관되게 설정할 수 있습니다.
