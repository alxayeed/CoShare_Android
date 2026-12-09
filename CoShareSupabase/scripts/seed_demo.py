#!/usr/bin/env python3
"""
Idempotent demo data seeder for CoShare Supabase (local Docker stack or remote hosted project).

Usage:
  python3 scripts/seed_demo.py --target local
  python3 scripts/seed_demo.py --target remote --project-ref zwsphynnizostjffgmio
"""

import argparse
import json
import os
import secrets
import subprocess
import sys
import urllib.error
import urllib.request
import uuid


LOCAL_API_URL = "http://127.0.0.1:54421/functions/v1/api"
LOCAL_AUTH_URL = "http://127.0.0.1:54421/auth/v1"
DEFAULT_REMOTE_REF = "zwsphynnizostjffgmio"


def http_json(url, method="GET", headers=None, body=None):
    hdrs = dict(headers or {})
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        hdrs["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, method=method, headers=hdrs)
    try:
        with urllib.request.urlopen(req) as resp:
            txt = resp.read().decode()
            return resp.status, (json.loads(txt) if txt else None)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()


def resolve_local_keys():
    nvm_node_dir = os.path.expanduser("~/.nvm/versions/node")
    env = os.environ.copy()
    if os.path.isdir(nvm_node_dir):
        versions = sorted(os.listdir(nvm_node_dir))
        if versions:
            env["PATH"] = os.path.join(nvm_node_dir, versions[-1], "bin") + ":" + env.get("PATH", "")

    out = subprocess.check_output(
        ["npx", "supabase", "status", "-o", "json"],
        env=env,
        text=True,
    )
    data = json.loads(out)
    anon = data.get("ANON_KEY") or data.get("anon_key")
    service = data.get("SERVICE_ROLE_KEY") or data.get("service_role_key")
    if not anon or not service:
        raise RuntimeError(f"Could not extract local keys from supabase status: {list(data.keys())}")
    return LOCAL_AUTH_URL, LOCAL_API_URL, anon, service


def resolve_remote_keys(project_ref):
    import gi

    gi.require_version("Secret", "1")
    from gi.repository import Secret

    svc = Secret.Service.get_sync(
        Secret.ServiceFlags.OPEN_SESSION | Secret.ServiceFlags.LOAD_COLLECTIONS,
        None,
    )
    mgmt_token = None
    for col in svc.get_collections():
        for item in col.get_items():
            if item.get_attributes().get("service") == "Supabase CLI":
                item.load_secret_sync(None)
                mgmt_token = item.get_secret().get_text()
                break
        if mgmt_token:
            break

    if not mgmt_token:
        mgmt_token = os.environ.get("SUPABASE_ACCESS_TOKEN")
    if not mgmt_token:
        raise RuntimeError("No Supabase CLI access token found in keyring or SUPABASE_ACCESS_TOKEN.")

    st, keys = http_json(
        f"https://api.supabase.com/v1/projects/{project_ref}/api-keys",
        headers={"Authorization": f"Bearer {mgmt_token}"},
    )
    if st != 200 or not isinstance(keys, list):
        raise RuntimeError(f"Failed to fetch remote api-keys ({st}): {keys}")

    anon = next(k["api_key"] for k in keys if k["name"] == "anon")
    service = next(k["api_key"] for k in keys if k["name"] == "service_role")
    return (
        f"https://{project_ref}.supabase.co/auth/v1",
        f"https://{project_ref}.supabase.co/functions/v1/api",
        anon,
        service,
    )


def seed_all(auth_base, api_base, anon_key, service_key):
    users_to_seed = [
        ("alxayeed@gmail.com", "Al Xayeed"),
        ("tanvir@coshare.test", "Tanvir Hasan"),
        ("rahim@coshare.test", "Rahim Uddin"),
        ("karim@coshare.test", "Karim Ahmed"),
    ]
    tokens = {}
    seed_pw = "CoShareSeed!2026#" + secrets.token_hex(8)

    _, existing_resp = http_json(
        f"{auth_base}/admin/users?page=1&per_page=200",
        headers={"apikey": service_key, "Authorization": f"Bearer {service_key}"},
    )
    existing_by_email = {
        u["email"].lower(): u for u in (existing_resp or {}).get("users", []) if u.get("email")
    }

    for email, full_name in users_to_seed:
        if email in existing_by_email:
            uid = existing_by_email[email]["id"]
            http_json(
                f"{auth_base}/admin/users/{uid}",
                method="PUT",
                headers={"apikey": service_key, "Authorization": f"Bearer {service_key}"},
                body={
                    "password": seed_pw,
                    "email_confirm": True,
                    "user_metadata": {"full_name": full_name, "name": full_name},
                },
            )
        else:
            st, created = http_json(
                f"{auth_base}/admin/users",
                method="POST",
                headers={"apikey": service_key, "Authorization": f"Bearer {service_key}"},
                body={
                    "email": email,
                    "password": seed_pw,
                    "email_confirm": True,
                    "user_metadata": {"full_name": full_name, "name": full_name},
                },
            )
            assert st in (200, 201), f"Create user {email} failed: {st} {created}"

        st, tok = http_json(
            f"{auth_base}/token?grant_type=password",
            method="POST",
            headers={"apikey": anon_key},
            body={"email": email, "password": seed_pw},
        )
        assert st == 200, f"Sign-in {email} failed: {st} {tok}"
        tokens[email] = tok["access_token"]

    def api(email, path, method="GET", body=None):
        return http_json(
            f"{api_base}{path}",
            method=method,
            headers={"Authorization": f"Bearer {tokens[email]}", "apikey": anon_key},
            body=body,
        )

    def accept_invite(invitee_email, project_id):
        st, ov = api(invitee_email, "/v1/projects")
        assert st == 200, f"Overview for {invitee_email} failed: {st} {ov}"
        inv = next((i for i in ov.get("pending_invites", []) if i["project_id"] == project_id), None)
        if inv:
            st, r = api(
                invitee_email,
                f"/v1/projects/{project_id}/members/{inv['member_id']}/respond",
                "POST",
                {"accept": True},
            )
            assert st == 204, f"Accept failed: {st} {r}"

    def ensure_active_partner(organizer_email, partner_email, project_id):
        st, det = api(organizer_email, f"/v1/projects/{project_id}")
        assert st == 200, f"Get details {project_id} failed: {st} {det}"
        active_emails = {
            m["email"].lower()
            for m in det.get("members", [])
            if m["status"] == "active" and m.get("email")
        }
        if partner_email not in active_emails:
            st, inv = api(organizer_email, f"/v1/projects/{project_id}/invites", "POST", {"email": partner_email})
            assert st == 200, f"Invite {partner_email} failed: {st} {inv}"
            accept_invite(partner_email, project_id)

    project_specs = [
        # 2 ventures organized by Tanvir, where alxayeed@gmail.com is Partner
        {
            "organizer": "tanvir@coshare.test",
            "name": "GreenHarvest Agro Farm",
            "description": "Seasonal mango & greenhouse vegetable venture in Rajshahi.",
            "color_hex": "#0891B2",
            "target_capital": 500000,
            "target_end_date": "2027-06-30",
            "partners": ["rahim@coshare.test", "karim@coshare.test", "alxayeed@gmail.com"],
            "pending_partners": [],
            "prereg": [],
            "entries": [
                ("tanvir@coshare.test", "capital_deposit", "vault", 150000, "Initial capital contribution (Tanvir)", "2026-12-01"),
                ("rahim@coshare.test", "capital_deposit", "vault", 120000, "Initial capital contribution (Rahim)", "2026-12-01"),
                ("karim@coshare.test", "capital_deposit", "vault", 80000, "Initial capital contribution (Karim)", "2026-12-02"),
                ("tanvir@coshare.test", "expense", "vault", 45000, "Land lease & soil preparation", "2026-12-03"),
                ("rahim@coshare.test", "expense", "vault", 32000, "Drip irrigation & pump setup", "2026-12-04"),
                ("tanvir@coshare.test", "income", "vault", 28000, "Early winter crop wholesale batch", "2026-12-05"),
                ("alxayeed@gmail.com", "capital_deposit", "vault", 90000, "Partner equity deposit (Al Xayeed) — GreenHarvest Agro Farm", "2026-12-06"),
            ],
            "capital_call": ("Q1 Organic Fertilizer & Mulch Round", 25000, "2026-12-20"),
            "messages": [
                ("tanvir@coshare.test", "Soil prep and drip irrigation receipts are now logged in the ledger."),
                ("rahim@coshare.test", "Awesome, first wholesale sale is posted too — check vault balance."),
            ],
        },
        {
            "organizer": "tanvir@coshare.test",
            "name": "Padma Cold Storage",
            "description": "Modular solar-assisted cold storage facility near Munshiganj.",
            "color_hex": "#6366F1",
            "target_capital": 1200000,
            "target_end_date": "2027-12-31",
            "partners": ["rahim@coshare.test", "alxayeed@gmail.com"],
            "pending_partners": ["karim@coshare.test"],
            "prereg": ["sadia.demo@coshare.test"],
            "entries": [
                ("tanvir@coshare.test", "capital_deposit", "vault", 300000, "Phase 1 warehouse equity deposit (Tanvir)", "2026-12-02"),
                ("rahim@coshare.test", "capital_deposit", "vault", 250000, "Phase 1 warehouse equity deposit (Rahim)", "2026-12-03"),
                ("tanvir@coshare.test", "expense", "vault", 120000, "Solar inverter & compressor advance", "2026-12-04"),
                ("alxayeed@gmail.com", "capital_deposit", "vault", 150000, "Partner equity deposit (Al Xayeed) — Padma Cold Storage", "2026-12-06"),
            ],
            "capital_call": None,
            "messages": [],
        },
        # 3 ventures organized by alxayeed@gmail.com
        {
            "organizer": "alxayeed@gmail.com",
            "name": "Mango Orchard Collective",
            "description": "4-acre export-grade Himsagar & Amrapali orchard in Chapainawabganj.",
            "color_hex": "#10B981",
            "target_capital": 600000,
            "target_end_date": "2027-08-31",
            "partners": ["tanvir@coshare.test", "rahim@coshare.test"],
            "pending_partners": [],
            "prereg": [],
            "entries": [
                ("alxayeed@gmail.com", "capital_deposit", "vault", 200000, "Lead equity & orchard lease deposit (Al Xayeed)", "2026-12-01"),
                ("tanvir@coshare.test", "capital_deposit", "vault", 120000, "Partner capital deposit (Tanvir)", "2026-12-02"),
                ("rahim@coshare.test", "capital_deposit", "vault", 100000, "Partner capital deposit (Rahim)", "2026-12-02"),
                ("alxayeed@gmail.com", "expense", "vault", 68000, "Annual orchard lease & fencing", "2026-12-03"),
                ("tanvir@coshare.test", "expense", "vault", 24000, "Pruning & winter pest protection", "2026-12-04"),
                ("alxayeed@gmail.com", "income", "vault", 35000, "Pre-season buyer booking advance", "2026-12-05"),
            ],
            "capital_call": ("Pre-Bloom Fertilization & Irrigation", 30000, "2026-12-25"),
            "messages": [
                ("alxayeed@gmail.com", "Orchard lease and fencing receipts are uploaded. Let's review the pre-bloom budget."),
                ("rahim@coshare.test", "Looks clean! I will cover my share of the fertilization round this week."),
            ],
        },
        {
            "organizer": "alxayeed@gmail.com",
            "name": "Chattogram Logistics Van",
            "description": "Shared commercial refrigerated delivery van for Dhaka–Chattogram corridor.",
            "color_hex": "#F59E0B",
            "target_capital": 850000,
            "target_end_date": "2028-03-31",
            "partners": ["karim@coshare.test"],
            "pending_partners": [],
            "prereg": ["sadia.demo@coshare.test"],
            "entries": [
                ("alxayeed@gmail.com", "capital_deposit", "vault", 320000, "Fleet downpayment share (Al Xayeed)", "2026-12-01"),
                ("karim@coshare.test", "capital_deposit", "vault", 220000, "Fleet downpayment share (Karim)", "2026-12-02"),
                ("alxayeed@gmail.com", "expense", "vault", 54000, "GPS tracker, permit & commercial insurance", "2026-12-04"),
                ("karim@coshare.test", "income", "vault", 42000, "First week Dhaka–Cumilla cold cargo trips", "2026-12-06"),
            ],
            "capital_call": None,
            "messages": [
                ("alxayeed@gmail.com", "Commercial permits and GPS tracking are active. Weekly trip logs start today."),
            ],
        },
        {
            "organizer": "alxayeed@gmail.com",
            "name": "Sylhet Eco Cottage",
            "description": "Boutique hillside A-frame eco stay near Sreemangal tea gardens.",
            "color_hex": "#8B5CF6",
            "target_capital": 1500000,
            "target_end_date": "2028-01-15",
            "partners": ["tanvir@coshare.test", "karim@coshare.test"],
            "pending_partners": [],
            "prereg": [],
            "entries": [
                ("alxayeed@gmail.com", "capital_deposit", "vault", 450000, "Land & architectural planning capital (Al Xayeed)", "2026-12-01"),
                ("tanvir@coshare.test", "capital_deposit", "vault", 300000, "Timber & foundation capital (Tanvir)", "2026-12-03"),
                ("karim@coshare.test", "capital_deposit", "vault", 250000, "Solar & interior capital (Karim)", "2026-12-04"),
                ("alxayeed@gmail.com", "expense", "vault", 185000, "Site grading & bamboo/timber advance", "2026-12-05"),
            ],
            "capital_call": None,
            "messages": [
                ("alxayeed@gmail.com", "Site grading completed ahead of schedule; timber delivery starts Monday."),
            ],
        },
    ]

    for spec in project_specs:
        org = spec["organizer"]
        st, ov = api(org, "/v1/projects")
        assert st == 200, f"Overview for {org} failed: {st} {ov}"
        by_name = {p["name"]: p["id"] for p in ov.get("projects", [])}
        pid = by_name.get(spec["name"])
        created_now = False
        if not pid:
            st, created = api(org, "/v1/projects", "POST", {
                "name": spec["name"],
                "description": spec["description"],
                "project_type": "shared_business",
                "currency": "BDT",
                "color_hex": spec["color_hex"],
                "target_capital": spec["target_capital"],
                "target_end_date": spec["target_end_date"],
            })
            assert st == 201, f"Create {spec['name']} failed: {st} {created}"
            pid = created["id"]
            created_now = True

        for partner in spec["partners"]:
            ensure_active_partner(org, partner, pid)
        if created_now:
            for pending in spec["pending_partners"]:
                api(org, f"/v1/projects/{pid}/invites", "POST", {"email": pending})
            for prereg in spec["prereg"]:
                api(org, f"/v1/projects/{pid}/invites", "POST", {"email": prereg})

        _, ex_entries = api(org, f"/v1/projects/{pid}/entries")
        if len(ex_entries.get("entries", [])) == 0:
            last_entry_id = None
            for actor, etype, custody, amt, desc, occ in spec["entries"]:
                st, e_res = api(actor, f"/v1/projects/{pid}/entries", "POST", {
                    "idempotency_key": str(uuid.uuid4()),
                    "entry_type": etype,
                    "custody": custody,
                    "amount": amt,
                    "description": desc,
                    "occurred_on": occ,
                })
                assert st in (200, 201), f"Entry {desc} failed: {st} {e_res}"
                if isinstance(e_res, dict) and e_res.get("entry"):
                    last_entry_id = e_res["entry"]["id"]

            if spec["capital_call"]:
                title, amt_pm, due_on = spec["capital_call"]
                st, cc = api(org, f"/v1/projects/{pid}/capital-calls", "POST", {
                    "title": title,
                    "amount_per_member": amt_pm,
                    "due_on": due_on,
                })
                assert st == 201, f"Capital call {title} failed: {st} {cc}"

            for idx, (sender, msg) in enumerate(spec["messages"]):
                payload = {"content": msg}
                if idx == len(spec["messages"]) - 1 and last_entry_id and spec["name"] == "GreenHarvest Agro Farm":
                    payload["referenced_entry_id"] = last_entry_id
                api(sender, f"/v1/projects/{pid}/messages", "POST", payload)

    _, ov_me = api("alxayeed@gmail.com", "/v1/projects")
    print(f"Seeded {len(ov_me.get('projects', []))} projects for alxayeed@gmail.com:")
    for proj in ov_me.get("projects", []):
        _, det = api("alxayeed@gmail.com", f"/v1/projects/{proj['id']}")
        my_mem = next(m for m in det["members"] if m.get("email", "").lower() == "alxayeed@gmail.com")
        active_count = sum(1 for m in det["members"] if m["status"] == "active")
        print(f"  - {proj['name']} | role={my_mem['role_name']} | vault={proj['vault_balance']} | active={active_count}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--target", choices=["local", "remote"], required=True)
    parser.add_argument("--project-ref", default=DEFAULT_REMOTE_REF)
    args = parser.parse_args()

    if args.target == "local":
        auth_base, api_base, anon_key, service_key = resolve_local_keys()
    else:
        auth_base, api_base, anon_key, service_key = resolve_remote_keys(args.project_ref)

    seed_all(auth_base, api_base, anon_key, service_key)


if __name__ == "__main__":
    main()
