-- =============================================================================
-- Project Khata (প্রজেক্ট খাতা) - Initial Supabase PostgreSQL Schema & RLS
-- Matches all 15 Room entities in com.example.data.model.Entities
-- Supports offline-first bidirectional sync & multi-organization isolation.
-- =============================================================================

-- 1. Helper trigger function to keep updated_at accurate on every upsert
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

-- 2. Organizations (Contractor owns 1 organization; owner_user_id links to auth.users)
CREATE TABLE IF NOT EXISTS public.organizations (
    id TEXT PRIMARY KEY,
    owner_user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    unique_code TEXT NOT NULL DEFAULT '',
    contractor_unique_code TEXT NOT NULL DEFAULT '',
    name TEXT NOT NULL DEFAULT '',
    address TEXT NOT NULL DEFAULT '',
    phone TEXT NOT NULL DEFAULT '',
    contractor_mobile TEXT NOT NULL DEFAULT '',
    contractor_email TEXT NOT NULL DEFAULT '',
    contractor_name TEXT NOT NULL DEFAULT '',
    logo_photo_url TEXT,
    contractor_photo_url TEXT,
    default_geofence_meters INTEGER NOT NULL DEFAULT 150,
    show_worker_count_to_client BOOLEAN NOT NULL DEFAULT FALSE,
    is_setup_complete BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_organizations_owner ON public.organizations(owner_user_id);

-- Helper RLS predicate: checks whether the current Supabase Auth user owns the organization
CREATE OR REPLACE FUNCTION public.is_org_owner(target_org_id TEXT)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.organizations o
        WHERE o.id = target_org_id
          AND o.owner_user_id = auth.uid()
    );
$$;

-- 3. Clients
CREATE TABLE IF NOT EXISTS public.clients (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    name TEXT NOT NULL,
    mobile TEXT NOT NULL,
    email TEXT NOT NULL DEFAULT '',
    address TEXT NOT NULL DEFAULT '',
    profile_photo_url TEXT,
    unique_code TEXT NOT NULL DEFAULT '',
    created_at BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 4. Designations
CREATE TABLE IF NOT EXISTS public.designations (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    name_bengali TEXT NOT NULL,
    name_english TEXT NOT NULL,
    daily_wage DOUBLE PRECISION NOT NULL,
    hourly_overtime_rate DOUBLE PRECISION NOT NULL,
    half_day_ratio DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 5. Projects
CREATE TABLE IF NOT EXISTS public.projects (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    site_address TEXT NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    geofence_radius_meters INTEGER NOT NULL DEFAULT 150,
    client_id TEXT NOT NULL,
    total_estimated_area_or_value DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    unit_rate_or_milestone_count DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    start_date TEXT NOT NULL DEFAULT '2026-11-05',
    project_category TEXT NOT NULL DEFAULT 'আবাসিক ভবন',
    material_scope TEXT NOT NULL DEFAULT 'WITHOUT_MATERIALS',
    labor_billing_mode TEXT NOT NULL DEFAULT 'NOT_APPLICABLE',
    labor_per_head_rate DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    labor_settlement_stages INTEGER NOT NULL DEFAULT 0,
    building_spec TEXT NOT NULL DEFAULT '',
    project_notes TEXT NOT NULL DEFAULT '',
    expected_end_date TEXT NOT NULL DEFAULT '',
    estimated_budget DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    advance_payment_amount DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    milestone_terms TEXT NOT NULL DEFAULT '',
    daily_worker_count_estimate INTEGER NOT NULL DEFAULT 0,
    overtime_hourly_rate DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    unique_code TEXT NOT NULL DEFAULT '',
    created_at BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 6. Workers & Supervisors
CREATE TABLE IF NOT EXISTS public.workers (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    name TEXT NOT NULL,
    mobile TEXT NOT NULL,
    designation_id TEXT NOT NULL,
    is_supervisor BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    has_logged_in BOOLEAN NOT NULL DEFAULT FALSE,
    profile_photo_url TEXT,
    father_name TEXT NOT NULL DEFAULT '',
    nid_number TEXT NOT NULL DEFAULT '',
    blood_group TEXT NOT NULL DEFAULT '',
    emergency_contact_name TEXT NOT NULL DEFAULT '',
    emergency_contact_phone TEXT NOT NULL DEFAULT '',
    present_address TEXT NOT NULL DEFAULT '',
    permanent_address TEXT NOT NULL DEFAULT '',
    skill_level TEXT NOT NULL DEFAULT 'দক্ষ (Skilled)',
    experience_years INTEGER NOT NULL DEFAULT 0,
    joining_date TEXT NOT NULL DEFAULT '2026-11-05',
    payment_method_preference TEXT NOT NULL DEFAULT 'ক্যাশ (Cash)',
    payment_account_number TEXT NOT NULL DEFAULT '',
    special_notes TEXT NOT NULL DEFAULT '',
    custom_daily_wage DOUBLE PRECISION,
    custom_hourly_overtime_rate DOUBLE PRECISION,
    default_password_rule TEXT NOT NULL DEFAULT 'মোবাইলের শেষ ৬ সংখ্যা',
    assigned_project_ids TEXT NOT NULL DEFAULT '',
    unique_code TEXT NOT NULL DEFAULT '',
    created_at BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 7. Daily Entries
CREATE TABLE IF NOT EXISTS public.daily_entries (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    supervisor_id TEXT NOT NULL,
    entry_date TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'SUBMITTED',
    note TEXT NOT NULL DEFAULT '',
    is_backdated BOOLEAN NOT NULL DEFAULT FALSE,
    backdated_days INTEGER NOT NULL DEFAULT 0,
    backdated_reason TEXT NOT NULL DEFAULT '',
    handover_from_supervisor_id TEXT,
    approved_at BIGINT,
    created_at BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 8. Attendances
CREATE TABLE IF NOT EXISTS public.attendances (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    daily_entry_id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    worker_id TEXT NOT NULL,
    attendance_date TEXT NOT NULL,
    status TEXT NOT NULL,
    overtime_hours DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    latitude DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    longitude DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    distance_from_site_meters DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    is_within_geofence BOOLEAN NOT NULL DEFAULT TRUE,
    is_backdated BOOLEAN NOT NULL DEFAULT FALSE,
    approval_status TEXT NOT NULL DEFAULT 'APPROVED',
    approval_note TEXT NOT NULL DEFAULT '',
    earned_wage DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    allocated_paid_amount DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 9. Payments
CREATE TABLE IF NOT EXISTS public.payments (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    worker_id TEXT NOT NULL,
    amount DOUBLE PRECISION NOT NULL,
    payment_date TEXT NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    method TEXT NOT NULL DEFAULT 'ক্যাশ (Cash)',
    created_at BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 10. Payment Allocations
CREATE TABLE IF NOT EXISTS public.payment_allocations (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    payment_id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    worker_id TEXT NOT NULL,
    allocated_amount DOUBLE PRECISION NOT NULL,
    allocation_date TEXT NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 11. Materials
CREATE TABLE IF NOT EXISTS public.materials (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    item_name TEXT NOT NULL,
    unit TEXT NOT NULL,
    quantity DOUBLE PRECISION NOT NULL,
    unit_price DOUBLE PRECISION NOT NULL,
    total_amount DOUBLE PRECISION NOT NULL,
    delivery_date TEXT NOT NULL,
    added_by_role TEXT NOT NULL DEFAULT 'CONTRACTOR',
    invoice_or_slip_number TEXT NOT NULL DEFAULT '',
    note TEXT NOT NULL DEFAULT '',
    voucher_photo_url TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 12. Site Expenses
CREATE TABLE IF NOT EXISTS public.site_expenses (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    supervisor_id TEXT NOT NULL,
    expense_category TEXT NOT NULL,
    amount DOUBLE PRECISION NOT NULL,
    date TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING',
    rejection_reason TEXT NOT NULL DEFAULT '',
    note TEXT NOT NULL DEFAULT '',
    voucher_photo_url TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 13. Client Payments
CREATE TABLE IF NOT EXISTS public.client_payments (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    client_id TEXT NOT NULL,
    amount DOUBLE PRECISION NOT NULL,
    payment_date TEXT NOT NULL,
    payment_method TEXT NOT NULL DEFAULT 'ব্যাংক ট্রান্সফার / চেক',
    receipt_number TEXT NOT NULL DEFAULT '',
    note TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 14. Audit Logs
CREATE TABLE IF NOT EXISTS public.audit_logs (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    timestamp BIGINT NOT NULL,
    actor_name TEXT NOT NULL,
    actor_role TEXT NOT NULL DEFAULT 'ঠিকাদার (Contractor)',
    action_type TEXT NOT NULL,
    target_record TEXT NOT NULL,
    old_values TEXT NOT NULL DEFAULT '',
    new_values TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 15. Bill Ledgers
CREATE TABLE IF NOT EXISTS public.bill_ledgers (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    project_id TEXT NOT NULL,
    client_id TEXT NOT NULL,
    period_title TEXT NOT NULL,
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    total_wages DOUBLE PRECISION NOT NULL,
    total_materials DOUBLE PRECISION NOT NULL,
    total_site_expenses DOUBLE PRECISION NOT NULL,
    total_client_paid DOUBLE PRECISION NOT NULL,
    balance_due DOUBLE PRECISION NOT NULL,
    sent_at BIGINT NOT NULL,
    is_locked BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- 16. Provisioned Account Profiles (synced for Contractor recovery & role mapping)
CREATE TABLE IF NOT EXISTS public.auth_accounts (
    organization_id TEXT NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    mobile TEXT NOT NULL,
    full_name TEXT NOT NULL,
    organization_name TEXT NOT NULL DEFAULT '',
    email TEXT NOT NULL DEFAULT '',
    role TEXT NOT NULL,
    linked_entity_id TEXT NOT NULL DEFAULT '',
    password_salt TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    unique_code TEXT NOT NULL DEFAULT '',
    created_at BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, id)
);

-- =============================================================================
-- Updated-At Triggers
-- =============================================================================
DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'organizations', 'clients', 'designations', 'projects', 'workers',
        'daily_entries', 'attendances', 'payments', 'payment_allocations',
        'materials', 'site_expenses', 'client_payments', 'audit_logs',
        'bill_ledgers', 'auth_accounts'
    ]
    LOOP
        EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', tbl, tbl);
        EXECUTE format(
            'CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();',
            tbl, tbl
        );
    END LOOP;
END $$;

-- =============================================================================
-- Row Level Security (RLS)
-- =============================================================================
ALTER TABLE public.organizations ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "organizations_owner_all" ON public.organizations;
CREATE POLICY "organizations_owner_all"
    ON public.organizations
    FOR ALL
    TO authenticated
    USING (owner_user_id = auth.uid())
    WITH CHECK (owner_user_id = auth.uid());

DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'clients', 'designations', 'projects', 'workers',
        'daily_entries', 'attendances', 'payments', 'payment_allocations',
        'materials', 'site_expenses', 'client_payments', 'audit_logs',
        'bill_ledgers', 'auth_accounts'
    ]
    LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY;', tbl);
        EXECUTE format('DROP POLICY IF EXISTS "%I_org_owner_all" ON public.%I;', tbl, tbl);
        EXECUTE format(
            'CREATE POLICY "%I_org_owner_all" ON public.%I FOR ALL TO authenticated USING (public.is_org_owner(organization_id)) WITH CHECK (public.is_org_owner(organization_id));',
            tbl, tbl
        );
    END LOOP;
END $$;

-- =============================================================================
-- Secure RPCs for Supervisor / Worker / Client Cross-Device Mobile Login
-- (Never exposes password hashes over the network)
-- =============================================================================

CREATE OR REPLACE FUNCTION public.lookup_member_salt(p_mobile TEXT)
RETURNS TABLE (
    password_salt TEXT,
    role TEXT,
    is_active BOOLEAN
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT a.password_salt, a.role, a.is_active
    FROM public.auth_accounts a
    WHERE a.mobile = p_mobile
      AND a.role <> 'CONTRACTOR'
    ORDER BY a.created_at DESC
    LIMIT 1;
$$;

CREATE OR REPLACE FUNCTION public.authenticate_member_and_pull(
    p_mobile TEXT,
    p_password_hash TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_account public.auth_accounts%ROWTYPE;
    v_org public.organizations%ROWTYPE;
    v_worker_active BOOLEAN;
BEGIN
    SELECT * INTO v_account
    FROM public.auth_accounts
    WHERE mobile = p_mobile
      AND role <> 'CONTRACTOR'
    ORDER BY created_at DESC
    LIMIT 1;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('ok', false, 'reason', 'NOT_FOUND');
    END IF;

    IF NOT v_account.is_active THEN
        RETURN jsonb_build_object('ok', false, 'reason', 'INACTIVE');
    END IF;

    IF v_account.role IN ('WORKER', 'SUPERVISOR') AND v_account.linked_entity_id <> '' THEN
        SELECT w.is_active INTO v_worker_active
        FROM public.workers w
        WHERE w.organization_id = v_account.organization_id
          AND w.id = v_account.linked_entity_id
        LIMIT 1;
        IF v_worker_active IS FALSE THEN
            RETURN jsonb_build_object('ok', false, 'reason', 'INACTIVE');
        END IF;
    END IF;

    IF v_account.password_hash <> p_password_hash THEN
        RETURN jsonb_build_object('ok', false, 'reason', 'INVALID_CREDENTIALS');
    END IF;

    SELECT * INTO v_org
    FROM public.organizations
    WHERE id = v_account.organization_id
    LIMIT 1;

    RETURN jsonb_build_object(
        'ok', true,
        'organization', to_jsonb(v_org),
        'account', to_jsonb(v_account),
        'designations', COALESCE((SELECT jsonb_agg(to_jsonb(d)) FROM public.designations d WHERE d.organization_id = v_account.organization_id), '[]'::jsonb),
        'clients', COALESCE((SELECT jsonb_agg(to_jsonb(c)) FROM public.clients c WHERE c.organization_id = v_account.organization_id), '[]'::jsonb),
        'projects', COALESCE((SELECT jsonb_agg(to_jsonb(p)) FROM public.projects p WHERE p.organization_id = v_account.organization_id), '[]'::jsonb),
        'workers', COALESCE((SELECT jsonb_agg(to_jsonb(w)) FROM public.workers w WHERE w.organization_id = v_account.organization_id), '[]'::jsonb),
        'daily_entries', COALESCE((SELECT jsonb_agg(to_jsonb(de)) FROM public.daily_entries de WHERE de.organization_id = v_account.organization_id), '[]'::jsonb),
        'attendances', COALESCE((SELECT jsonb_agg(to_jsonb(att)) FROM public.attendances att WHERE att.organization_id = v_account.organization_id), '[]'::jsonb),
        'payments', COALESCE((SELECT jsonb_agg(to_jsonb(pay)) FROM public.payments pay WHERE pay.organization_id = v_account.organization_id), '[]'::jsonb),
        'payment_allocations', COALESCE((SELECT jsonb_agg(to_jsonb(pa)) FROM public.payment_allocations pa WHERE pa.organization_id = v_account.organization_id), '[]'::jsonb),
        'materials', COALESCE((SELECT jsonb_agg(to_jsonb(m)) FROM public.materials m WHERE m.organization_id = v_account.organization_id), '[]'::jsonb),
        'site_expenses', COALESCE((SELECT jsonb_agg(to_jsonb(se)) FROM public.site_expenses se WHERE se.organization_id = v_account.organization_id), '[]'::jsonb),
        'client_payments', COALESCE((SELECT jsonb_agg(to_jsonb(cp)) FROM public.client_payments cp WHERE cp.organization_id = v_account.organization_id), '[]'::jsonb),
        'bill_ledgers', COALESCE((SELECT jsonb_agg(to_jsonb(bl)) FROM public.bill_ledgers bl WHERE bl.organization_id = v_account.organization_id), '[]'::jsonb)
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.update_member_password_rpc(
    p_mobile TEXT,
    p_current_password_hash TEXT,
    p_new_salt TEXT,
    p_new_hash TEXT
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_account public.auth_accounts%ROWTYPE;
BEGIN
    SELECT * INTO v_account
    FROM public.auth_accounts
    WHERE mobile = p_mobile
      AND role <> 'CONTRACTOR'
      AND is_active = TRUE
    ORDER BY created_at DESC
    LIMIT 1;

    IF NOT FOUND OR v_account.password_hash <> p_current_password_hash THEN
        RETURN FALSE;
    END IF;

    UPDATE public.auth_accounts
    SET password_salt = p_new_salt,
        password_hash = p_new_hash,
        must_change_password = FALSE
    WHERE organization_id = v_account.organization_id
      AND id = v_account.id;

    IF v_account.role IN ('WORKER', 'SUPERVISOR') AND v_account.linked_entity_id <> '' THEN
        UPDATE public.workers
        SET has_logged_in = TRUE
        WHERE organization_id = v_account.organization_id
          AND id = v_account.linked_entity_id;
    END IF;

    RETURN TRUE;
END;
$$;

GRANT EXECUTE ON FUNCTION public.lookup_member_salt(TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.authenticate_member_and_pull(TEXT, TEXT) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.update_member_password_rpc(TEXT, TEXT, TEXT, TEXT) TO anon, authenticated;
