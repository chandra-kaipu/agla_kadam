$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "Created .env from .env.example (dummy mode until paid keys are configured)."
}
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
