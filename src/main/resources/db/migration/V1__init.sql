-- V1__init.sql
-- PostgreSQL 16.3 compatible schema (NO extensions required)
create table if not exists asset_type (
  id uuid primary key,
  code text not null unique,
  name text not null
);

create table if not exists app_user (
  id uuid primary key,
  username text not null unique
);

create table if not exists wallet (
  id uuid primary key,
  owner_type text not null,
  owner_id uuid not null,
  name text not null,
  unique(owner_type, owner_id, name)
);

create table if not exists account (
  id uuid primary key,
  wallet_id uuid not null references wallet(id),
  asset_type_id uuid not null references asset_type(id),
  unique(wallet_id, asset_type_id)
);

create table if not exists account_balance (
  account_id uuid primary key references account(id),
  balance bigint not null,
  updated_at timestamptz not null default now(),
  constraint ck_balance_non_negative check (balance >= 0)
);

create table if not exists ledger_entry (
  id uuid primary key,
  tx_type text not null,
  reference text not null,
  idempotency_key text not null,
  created_at timestamptz not null default now()
);

create table if not exists ledger_posting (
  id uuid primary key,
  ledger_entry_id uuid not null references ledger_entry(id),
  account_id uuid not null references account(id),
  delta bigint not null
);

create index if not exists idx_posting_entry on ledger_posting(ledger_entry_id);

create table if not exists idempotency_record (
  id uuid primary key,
  endpoint text not null,
  idempotency_key text not null,
  request_hash text not null,
  ledger_entry_id uuid not null references ledger_entry(id),
  created_at timestamptz not null default now(),
  unique(endpoint, idempotency_key)
);
