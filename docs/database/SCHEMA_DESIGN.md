# ShadowBase Schema Design & Migration Scenario

## 1. Baseline Schema (Before Migration)

ShadowBase initializes fresh environments with two interdependent tables:

### `users`
| Column | Type | Constraints |
| :--- | :--- | :--- |
| `id` | BIGSERIAL | PRIMARY KEY |
| `username` | VARCHAR(100) | NOT NULL UNIQUE |
| `email` | VARCHAR(255) | NOT NULL |
| `status` | VARCHAR(50) | DEFAULT 'ACTIVE' |
| `created_at` | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

### `user_profiles`
| Column | Type | Constraints |
| :--- | :--- | :--- |
| `id` | BIGSERIAL | PRIMARY KEY |
| `user_id` | BIGINT | NOT NULL REFERENCES users(id) ON DELETE CASCADE |
| `first_name` | VARCHAR(100) | NULL |
| `last_name` | VARCHAR(100) | NULL |
| `phone` | VARCHAR(50) | NULL |
| `address` | TEXT | NULL |
| `bio` | TEXT | NULL |
| `updated_at` | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |

---

## 2. Table Merge Migration (Assignment Use Case)

The goal of this migration is to consolidate user profile attributes directly onto the `users` table:

```sql
-- 1. Expand users table with profile fields
ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(50);
ALTER TABLE users ADD COLUMN IF NOT EXISTS address TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;

-- 2. Migrate existing records
UPDATE users u
SET first_name = p.first_name,
    last_name = p.last_name,
    phone = p.phone,
    address = p.address,
    bio = p.bio
FROM user_profiles p
WHERE u.id = p.user_id;

-- 3. Contract: Drop the old table
DROP TABLE user_profiles;
```

---

## 3. Why It Breaks Live Production Traffic

In traditional deployment pipelines, running `DROP TABLE user_profiles;` before updating all distributed microservices causes unmigrated services to crash with:
```
PSQLException: ERROR: relation "user_profiles" does not exist
```

ShadowBase catches this automatically:
1. Replays actual production transaction streams onto the migrated clone.
2. Intercepts breaking `INSERT`, `UPDATE`, and `SELECT` queries targeting `user_profiles`.
3. Displays the failure count and error percentage in the developer dashboard before the change ever reaches production.
