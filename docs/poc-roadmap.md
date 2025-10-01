# PoC 구현 로드맵

## 1. 목표
- 소규모(예: 200~300개) 법무·인사 문서로 end-to-end RAG 체인 구성.
- bge-m3 로컬 임베딩 + pgvector 검색 + Spring AI 기반 API 검증.
- 핵심 시나리오(질의응답, 근거 제공, 필터링) 동작 확인 및 기준 SLA 측정.

## 2. 아키텍처 구성
1. **데이터 계층**
   - PostgreSQL 16 + pgvector 확장 (Docker Compose 사용).
   - 문서 메타데이터 테이블, 청크 테이블, 벡터 컬럼(`vector(1024)` 등) 설계.
2. **임베딩 서비스**
   - `bge-m3` 모델을 onnxruntime 또는 `llama.cpp`/`sentence-transformers`로 로컬 배포.
   - 배치 임베딩 스크립트(Spring Batch 혹은 Kotlin CLI)에서 REST/gRPC 호출.
3. **재순위화 서비스 (선택)**
   - `bge-reranker-base` 모델을 별도 REST 엔드포인트로 제공.
   - Spring 서비스 레이어에서 초기 Top-k 결과에 대해 호출.
4. **애플리케이션 레이어**
   - Spring Boot 애플리케이션: 문서 업로드 API, 검색/QA API, 헬스체크.
   - Spring AI Retrieval + Reranker + ChatClient 체인 구성.
5. **LLM 응답 생성**
   - 내부 LLM(예: Llama 3.1 8B Instruct) 또는 외부 OpenAI API (보안 검토 후) 연결.

## 3. 단계별 일정
1. **Week 1: 환경 세팅**
   - 로컬 Docker Compose(pgvector) 구동, 스키마 설계 및 마이그레이션 스크립트 작성.
   - 임베딩/리랭커 모델 다운로드 및 실행 스크립트 마련.
2. **Week 2: 데이터 파이프라인**
   - 문서 ingestion 도구 작성(PDF→텍스트, 메타데이터 입력).
   - 청킹 전략 실험(단락 기반 + 슬라이딩 윈도우) 및 파라미터 결정.
   - 임베딩 및 pgvector 저장 확인.
3. **Week 3: Retrieval & Rerank**
   - Spring AI Retriever 구성, pgvector 쿼리/메타데이터 필터링 구현.
   - bge-reranker 연동 및 latency 측정.
   - 기본 API(질의→컨텍스트 리스트) 제공.
4. **Week 4: RAG 체인 & 평가**
   - LLM 응답 생성을 포함한 통합 체인 구현.
   - QA 테스트셋으로 품질/성능 측정.
   - PoC 결과 리포트 작성 및 개선 항목 정리.

## 4. 필요한 산출물
- 스키마 정의서 및 Flyway/Liquibase 마이그레이션 스크립트.
- 문서 전처리/임베딩 파이프라인 코드 & 실행 방법.
- Spring Boot API 사양(Swagger/OpenAPI) 및 샘플 요청.
- PoC 평가 리포트(품질 지표, latency, 이슈 리스트).

## 5. 리스크 및 대응
- **모델 성능**: 사내 데이터와 언어 특화 튜닝 필요 시, LoRA 파인튜닝 옵션 준비.
- **리소스 제약**: GPU 부재 시 임베딩/리랭커 배치 처리로 오프로드, 양자화(4bit/8bit) 적용.
- **데이터 품질**: OCR 품질 저하 문서 대비 사전 정제, 에러 로그 수집.
- **보안**: PoC 단계에서도 접근제어 기본 구현, 민감 문서 제외 또는 마스킹.
