# 평가 전략

## 1. 평가 목표
- 검색 정확도와 응답 품질이 업무 요구치(정확도 ≥ 85%)를 충족하는지 검증.
- 시스템 성능(SLA) 및 안정성을 측정하여 운영 전 준비 상태 확인.

## 2. 평가 지표
- **Retrieval Recall@k**: 질문 대비 정답 문서를 Top-k(5, 10, 20) 내 포함 비율.
- **Precision@k / MRR**: 상위 결과의 적합성을 평가.
- **Rerank 향상도**: Reranker 적용 전후 Recall/Precision 비교, NDCG@k.
- **응답 품질**
  - Answer Exact Match / F1 (정답이 구조화된 경우).
  - 인간 평가(법무/인사 Subject Matter Expert) 3점 척도: 정확성, 완결성, 근거 적합성.
- **출처 적합성**: 제시된 근거 문서와 응답 간 일치 여부.
- **Latency 지표**: end-to-end 응답시간(p50, p95), 임베딩/리랭크/LLM 단계별 시간.

## 3. QA 테스트셋 구성
1. **소스 확보**
   - 실제 문의 기록, 이메일, 회의록에서 질문 유형 추출(개인정보 제거).
   - 사내 규정 변경 이력, 법령 FAQ 등 공개 자료 기반.
2. **질문 유형 분류**
   - 규정 해석(예: 휴가 규정 적용), 절차 문의(징계 절차), 법령 준수 확인.
   - 예외/특수 케이스, 최신 개정사항 확인, 문서 필터링 필요 질의.
3. **정답 라벨링**
   - SME가 참조해야 할 문서/조항 지정, 필요 시 응답 서술 작성.
   - 라벨 형식: `question`, `expected_documents`, `gold_answer`, `filters`.
4. **셋 분할**
   - Train(튜닝용) 60%, Validation 20%, Test 20% (PoC 단계는 Test 100개 목표).

## 4. 평가 절차
1. 파이프라인 실행 → Retrieval 결과 로그 저장.
2. 자동 메트릭 계산 스크립트 실행(Python notebook 또는 Kotlin CLI).
3. SME가 샘플(예: 주간 20개) 수동 평가 → 피드백 기록.
4. Reranker 파라미터/Top-k 조정 후 재평가 → 개선 추적.

## 5. 도구 및 자동화
- Python 기반 평가 스크립트: `pandas`, `scikit-learn`, `ragas`(가능 시).
- Latency 측정: Spring Micrometer, Prometheus exporter.
- 대시보드: Grafana에 평가 결과/지표 업로드.

## 6. 승인 기준
- Retrieval Recall@10 ≥ 85%, Rerank 적용 후 ≥ 90%.
- SME 평가 평균 2.5/3 이상, 심각 오류율(잘못된 법령 인용) ≤ 5%.
- p95 응답 지연 ≤ 2.5초, 시스템 오류율 ≤ 1%.

## 7. 향후 개선 항목
- 사용자 피드백 수집 폼 → 평가 데이터 자동 축적.
- Active Learning: 오답 케이스를 재학습/튜닝 데이터로 활용.
- 지속적 평가 파이프라인(CI) 구축: 주간 자동 리포트.
