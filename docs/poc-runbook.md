# PoC 실행 가이드

## 사전 준비
- Docker Desktop 혹은 호환 컨테이너 런타임 설치.
- Java 21 환경 및 Gradle Wrapper 사용(네트워크 제한 시 Gradle 오프라인 배포본 필요).
- `.env.example`을 참고해 테스트 계정 환경 변수를 설정(예: `export RAG_ADMIN_USERNAME=admin RAG_ADMIN_PASSWORD=admin123`).

## 1. PostgreSQL + 임베딩/리랭커 기동
```bash
docker compose up -d pgvector bge-m3-embed bge-m3-reranker
```
- 최초 기동 시 `V1__init_schema.sql` Flyway 마이그레이션이 실행되고 임베딩/리랭커 서비스 모델 다운로드가 시작됩니다(초기 1~2분 소요).

## 2. 애플리케이션 실행
네트워크 제한 환경에서는 Gradle 배포본을 미리 받아 로컬에 두고 `GRADLE_USER_HOME`을 프로젝트 내부로 지정합니다.
```bash
export GRADLE_USER_HOME=$(pwd)/.gradle
GRADLE_USER_HOME=$(pwd)/.gradle ./gradlew bootRun
```
- 기본 구성은 로컬 Docker 임베딩/리랭커 서비스(`RemoteEmbeddingClient`)를 사용합니다. 모델을 사용하지 않고 싶다면 `--spring.profiles.active=mock-embedding`으로 Mock 모드를 활성화하세요.
- LLM 응답을 사용하려면 `spring.ai.ollama.base-url` 등 Spring AI 설정을 환경 변수/`application.yml`에 지정해야 합니다.
- 애플리케이션이 기동되면 `http://localhost:8080`에서 REST API 호출이 가능합니다.

## 3. 문서 적재 테스트
```bash
curl -X POST http://localhost:8080/api/v1/documents \
  -u admin:admin123 \
  -H 'Content-Type: application/json' \
  -d '{
        "title": "휴가 규정",
        "doc_type": "HR_POLICY",
        "organization": "HR",
        "summary": "연차 및 특별휴가 규정",
        "content": "1. 연차는 입사일 기준...
... (생략) ..."
      }'
```
- 응답에는 `document_id`와 사용 중인 임베딩 차원이 포함됩니다.

## 4. 검색 테스트
```bash
curl -X POST http://localhost:8080/api/v1/retrieval \
  -u user:user123 \
  -H 'Content-Type: application/json' \
  -d '{
        "query": "연차 사용 가능 시기",
        "top_k": 5,
        "filters": { "doc_type": "HR_POLICY" }
      }'
```
- 결과는 Top-k 청크와 유사도 점수, 문서 제목, 메타데이터를 반환합니다.

## 5. 질의응답 체인 테스트
```bash
curl -X POST http://localhost:8080/api/v1/qa \
  -u user:user123 \
  -H 'Content-Type: application/json' \
  -d '{
        "question": "연차를 이월할 수 있나요?",
        "top_k": 20,
        "rerank_top_n": 5,
        "filters": { "doc_type": "HR_POLICY" }
      }'
```
- LLM이 구성되어 있으면 답변과 함께 사용된 청크 목록이 반환됩니다(미구성 시 안내 메시지 제공).

## 6. 종료 및 정리
```bash
docker compose down
```
- 테스트 데이터 초기화를 원할 경우 `document_chunks`, `documents` 테이블을 비우고 Flyway 이력을 유지합니다.

## 7. 다음 단계
- bge-m3 임베딩/리랭커 서비스 성능 튜닝 및 GPU 배포 전략 수립.
- QA 체인 프롬프트/출력 포맷 고도화 및 추가 평가 자동화.
- 보안 강화를 위한 비밀번호 해시 적용 및 운영용 비밀 저장소 연동.
