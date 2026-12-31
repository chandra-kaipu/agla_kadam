from __future__ import annotations

from dataclasses import asdict, dataclass


@dataclass(frozen=True)
class OfficialSourceRecord:
    service_code: str
    title: str
    authority: str
    url: str
    last_checked_date: str
    notes: str


OFFICIAL_SOURCES: tuple[OfficialSourceRecord, ...] = (
    OfficialSourceRecord(
        service_code="BANK_DEPOSIT",
        title="Bank Deposit & KYC Cash Threshold Guidelines",
        authority="Reserve Bank of India (RBI)",
        url="https://www.rbi.org.in/",
        last_checked_date="2026-12-10",
        notes="PAN required for cash deposits of ₹50,000 or more; keep stamped counterfoil.",
    ),
    OfficialSourceRecord(
        service_code="BANK_BORROW",
        title="Fair Practices Code for Lenders",
        authority="Reserve Bank of India (RBI)",
        url="https://www.rbi.org.in/",
        last_checked_date="2026-12-10",
        notes="Banks decide loan eligibility independently; never pay upfront cash agents.",
    ),
    OfficialSourceRecord(
        service_code="BANK_TRANSFER",
        title="NEFT / RTGS Fund Transfer Guidelines",
        authority="Reserve Bank of India (RBI)",
        url="https://www.rbi.org.in/",
        last_checked_date="2026-12-10",
        notes="Verify beneficiary account number and 11-character IFSC character by character.",
    ),
    OfficialSourceRecord(
        service_code="CAR_LEARNER_LICENSE",
        title="Learner License Form 2, Form 1, Form 1A & LL Mock Test Bank",
        authority="Ministry of Road Transport & Highways (Sarathi Parivahan)",
        url="https://sarathi.parivahan.gov.in/",
        last_checked_date="2026-12-10",
        notes="Form 1A medical certificate mandatory for applicants aged 40+.",
    ),
    OfficialSourceRecord(
        service_code="CAR_DL_RENEWAL",
        title="Driving License Renewal Rules & Form 1A (Age 40+)",
        authority="Sarathi Parivahan (MoRTH)",
        url="https://sarathi.parivahan.gov.in/",
        last_checked_date="2026-12-10",
        notes="Fees vary by state; check expiry grace period and Form 1A medical fitness.",
    ),
    OfficialSourceRecord(
        service_code="CAR_OWNERSHIP_TRANSFER",
        title="Vehicle RC Ownership Transfer (Form 28, 29, 30, 35)",
        authority="Vahan Parivahan (MoRTH)",
        url="https://vahan.parivahan.gov.in/",
        last_checked_date="2026-12-10",
        notes="Seller reports within 14 days (same state) or 45 days (inter-state).",
    ),
    OfficialSourceRecord(
        service_code="POLICE_LOST_ITEM",
        title="Lost Article Citizen Guidance",
        authority="Digital Police Portal (MHA)",
        url="https://digitalpolice.gov.in/",
        last_checked_date="2026-12-10",
        notes="Lost Article certificates are issued via state citizen portals or station GD entry.",
    ),
    OfficialSourceRecord(
        service_code="POLICE_WRITTEN_COMPLAINT",
        title="Citizen Written Application & Emergency Helplines (112 / 1930)",
        authority="Digital Police Portal (MHA)",
        url="https://digitalpolice.gov.in/",
        last_checked_date="2026-12-10",
        notes="App formats only user-stated facts; does not file FIRs online.",
    ),
)


def list_official_sources() -> list[dict[str, str]]:
    return [asdict(item) for item in OFFICIAL_SOURCES]
