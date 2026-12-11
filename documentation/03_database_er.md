# ER diagram (Mermaid: paste into https://mermaid.live or view on GitHub)
```mermaid
erDiagram
  USERS ||--o{ CAMPAIGNS : owns
  USERS ||--o{ ADVERTISEMENTS : owns
  USERS ||--o{ PREDICTIONS : makes
  USERS ||--o{ GENERATED_ADVERTISEMENTS : saves
  CAMPAIGNS ||--o{ ADVERTISEMENTS : "has (SET NULL)"
  CAMPAIGNS ||--o{ PERFORMANCE_RECORDS : "has (CASCADE)"
  CAMPAIGNS ||--o{ PREDICTIONS : "may link"
  CAMPAIGNS ||--o{ GENERATED_ADVERTISEMENTS : "may link"
  ADVERTISEMENTS ||--o{ CREATIVE_ANALYSIS : "analysed as (CASCADE)"
  USERS { bigint id PK  varchar email UK  varchar password_hash  varchar full_name }
  CAMPAIGNS { bigint id PK  bigint user_id FK  varchar name  enum platform  decimal budget  enum status }
  ADVERTISEMENTS { bigint id PK  bigint user_id FK  bigint campaign_id FK  enum ad_type  varchar file_path }
  CREATIVE_ANALYSIS { bigint id PK  bigint advertisement_id FK  text extracted_text  longtext observations }
  PERFORMANCE_RECORDS { bigint id PK  bigint campaign_id FK  date record_date  bigint impressions  bigint clicks  decimal amount_spent  decimal revenue }
  PREDICTIONS { bigint id PK  bigint user_id FK  double click_probability  tinyint predicted_click  varchar category }
  GENERATED_ADVERTISEMENTS { bigint id PK  bigint user_id FK  bigint campaign_id FK  varchar headline  text caption }
```
Full SQL: `backend/src/main/resources/schema.sql` (primary keys, foreign keys, indexes on user_id and campaign/date).
