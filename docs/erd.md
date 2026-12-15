# ERD

> 위치: `docs/erd.md` · 실제 스키마의 원본은 `backend/src/main/resources/db/migration/` 의 Flyway SQL이다.
> 이 문서는 그림과 설계 이유를 기록하며, 스키마를 바꾸면 함께 갱신한다.

## 전체 구조

```mermaid
erDiagram
    users ||--o{ user_identities : "로그인 수단"
    users ||--o{ posts : "작성"
    users ||--o{ comments : "작성"
    users ||--o{ post_likes : "누름"
    users ||--o{ submissions : "제출"
    users ||--o{ bookmarks : "즐겨찾기"

    posts ||--o{ comments : "포함"
    posts ||--o{ post_likes : "받음"
    comments ||--o{ comments : "답글 (1단계)"

    problems ||--o{ problem_translations : "언어별 본문"
    problems ||--o{ problem_choices : "객관식 선택지"
    problem_choices ||--o{ problem_choice_translations : "언어별 선택지"
    problems ||--o{ problem_answers : "주관식 허용 정답"
    problems ||--o{ submissions : "제출됨"
    problem_choices ||--o{ submissions : "선택됨"
    problems ||--o{ bookmarks : "즐겨찾기됨"

    users {
        bigint id PK
        varchar nickname "UNIQUE lower(nickname)"
        varchar avatar_key "예: cat-01"
        varchar role "USER | ADMIN"
        varchar status "ACTIVE | BANNED | WITHDRAWN"
        timestamptz created_at
        timestamptz updated_at
        timestamptz withdrawn_at "nullable"
    }

    user_identities {
        bigint id PK
        bigint user_id FK
        varchar provider "GITHUB | GOOGLE"
        varchar provider_user_id "UNIQUE(provider, provider_user_id)"
        timestamptz created_at
    }

    posts {
        bigint id PK
        bigint author_id FK
        varchar title
        text content "Tiptap HTML, sanitize 후 저장"
        int view_count
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at "nullable"
    }

    comments {
        bigint id PK
        bigint post_id FK
        bigint author_id FK
        bigint parent_id FK "nullable"
        text content
        timestamptz created_at
        timestamptz deleted_at "nullable"
    }

    post_likes {
        bigint post_id PK, FK
        bigint user_id PK, FK
        timestamptz created_at
    }

    problems {
        bigint id PK
        varchar slug "UNIQUE"
        varchar type "MULTIPLE_CHOICE | SHORT_ANSWER"
        varchar category "LINUX | NETWORK | DATABASE | PROGRAMMING | CS"
        varchar difficulty "EASY | MEDIUM | HARD"
        boolean case_sensitive
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }

    problem_translations {
        bigint problem_id PK, FK
        varchar locale PK "ko | en | ja"
        varchar title
        text body "markdown"
        text explanation "nullable"
    }

    problem_choices {
        bigint id PK
        bigint problem_id FK
        varchar choice_key "UNIQUE(problem_id, choice_key), 예: a"
        boolean is_correct "활성 선택지 중 문제당 1개"
        boolean active
    }

    problem_choice_translations {
        bigint choice_id PK, FK
        varchar locale PK
        text content
    }

    problem_answers {
        bigint id PK
        bigint problem_id FK
        varchar answer
    }

    submissions {
        bigint id PK
        bigint user_id FK
        bigint problem_id FK
        bigint choice_id FK "객관식, nullable"
        varchar answer_text "주관식, nullable"
        boolean is_correct
        timestamptz created_at
    }

    bookmarks {
        bigint user_id PK, FK
        bigint problem_id PK, FK
        timestamptz created_at
    }
```

## 설계 결정 요약

### 회원
- 소셜 로그인만 지원 (GitHub, Google). 사용자 식별은 이메일이 아니라 `(provider, provider_user_id)`.
- 이메일은 수집하지 않는다.
- provider별로 별도 계정. 이메일 기준 자동 통합은 하지 않는다 (계정 탈취 위험). 계정 연결은 추후 로그인 상태에서 사용자가 직접.
- 닉네임은 대소문자 구분 없이 중복 금지. 최종 보장은 DB 유니크 인덱스 `lower(nickname)`.
- 프로필 이미지는 업로드 없이 서비스 제공 이미지 중 선택 (`avatar_key`).
- `status = WITHDRAWN`과 `withdrawn_at`은 CHECK로 항상 함께 존재.
- 탈퇴: `status = WITHDRAWN`, 닉네임을 `withdrawn-{id}`로 변경, `user_identities` 행은 hard delete (재가입 가능), 작성한 글·댓글은 soft delete. `users` 행은 FK 보존을 위해 남긴다.
- 역할은 `role` 컬럼 하나 (`EnumType.STRING`). 관리자 지정은 DB에서 직접.

### 게시판
- 게시판 하나. 카테고리, 공지, 이미지 첨부는 MVP 이후.
- 게시글·댓글 모두 soft delete. 일정 기간 후 영구 삭제 배치는 추후.
- 댓글 표시 규칙: 삭제된 댓글에 살아있는 답글이 있으면 "삭제된 댓글입니다", 없으면 숨김.
- 답글은 1단계. 답글에 답글을 달면 서버에서 원래 부모 id로 저장.
- 부모 댓글이 같은 게시글인지는 복합 FK `(post_id, parent_id) → comments(post_id, id)`로 DB가 보장.
- 좋아요: 복합 PK로 중복 방지, `INSERT ... ON CONFLICT DO NOTHING`.
- 좋아요 수, 댓글 수: MVP는 COUNT(목록은 GROUP BY 한 번). 측정 후 필요하면 비정규화 컬럼으로 전환 (학습 목적으로 두 단계를 모두 경험).
- 조회수: `view_count` 원자적 UPDATE, 중복 방지는 캐시 (Caffeine → Redis 학습 목적 전환).
- 본문 에디터는 Tiptap, HTML 저장 전 서버에서 allow-list sanitize.

### 문제
- 원본은 레포의 Markdown 파일, DB는 서비스용 복사본. `slug`로 연결하며 import는 멱등.
- 문제는 앱 시작 시 `ProblemImportService`가 전체를 한 트랜잭션으로 import. 나중의 관리자 업로드 API도 같은 서비스를 쓴다 (그때는 원본을 DB로 전환).
- 선택지는 파일에 적은 `choice_key`로 식별해 갱신한다. 지웠다 다시 만들지 않는다 (제출 기록이 `choice_id`를 참조). key는 재사용하지 않는다.
- 파일에서 빠진 선택지는 `active = false`. 정답 1개 제약은 활성 선택지 기준.
- 선택지 표시 순서는 저장하지 않고 화면에서 섞는다. 그래서 선택지 문구에 "A와 B 모두" 같은 순서 의존 표현을 쓰지 않는다.
- 제출한 선택지가 같은 문제의 선택지인지는 복합 FK로 DB가 보장. 문제 유형과 제출 유형의 일치는 서비스에서 검증.
- 카테고리는 CHECK 목록으로 고정. 추가 시 마이그레이션으로 CHECK 교체.
- 번역: 모든 문제에 ko 필수 (import 검증). 조회 fallback은 요청 언어 → en → ko.
- 허용 정답은 채점과 같은 정규화 함수로 저장한다.
- 문제 "삭제"는 `active = false` (숨김). 제출 기록과 즐겨찾기가 FK로 참조하므로 행은 지우지 않는다. 레포에서 파일을 지우면 import가 `active = false`로 바꾼다.
- 정답 수정 이력은 관리하지 않는다. 예전 제출은 "그 시점의 채점 결과" 로그로 둔다 (필요해지면 버전 컬럼 추가).
- 문제 열람과 채점은 누구나 가능, 기록은 로그인 사용자만 저장.
- 오답노트는 테이블 없이 `submissions`에서 문제별 최신 제출이 오답인 것을 쿼리.
