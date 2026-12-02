# Supabase Backend Setup for Project Khata (প্রজেক্ট খাতা)

Project Khata uses an **offline-first architecture**:
- Local **Room (SQLite)** remains the primary source of truth so all screens work offline with zero latency.
- **Supabase Auth** authenticates Contractor accounts (`email + password`) and manages JWT sessions.
- **Supabase Postgres (PostgREST)** syncs all 15 tables scoped per `organization_id` with Row Level Security (RLS).

## 1. Create a Supabase Project
1. Create a project at [supabase.com](https://supabase.com).
2. Copy your **Project URL** (`https://<project-ref>.supabase.co`) and **Anon / Publishable Key** from **Project Settings → API**.

## 2. Apply the SQL Schema Migration
You can apply [20261202000100_initial_schema.sql](./migrations/20261202000100_initial_schema.sql) in either way:

### Option A: Supabase CLI
```bash
supabase link --project-ref <your-project-ref>
supabase db push
```

### Option B: Supabase Dashboard SQL Editor
Open **SQL Editor → New Query**, paste the contents of `supabase/migrations/20261202000100_initial_schema.sql`, and click **Run**.

## 3. Configure Credentials in Android
### Option A: Build-time `.env` (Recommended for release/CI)
Copy `.env.example` to `.env` in the repository root (`.env` is gitignored):
```ini
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_ANON_KEY=your-supabase-anon-key
```
The Secrets Gradle Plugin injects these into `BuildConfig.SUPABASE_URL` and `BuildConfig.SUPABASE_ANON_KEY`.

### Option B: Runtime Setup in the App
Open **More → Settings → Cloud Sync & Supabase**, tap **Configure**, enter your Project URL and Anon Key, and tap **Test Connection** to verify both API reachability and schema readiness.

> **Tip for Contractor Sign-Up testing:** In Supabase Dashboard under **Authentication → Providers → Email**, disable **Confirm email** during development if you want newly registered Contractor accounts to receive an immediate JWT session without waiting for email verification.
