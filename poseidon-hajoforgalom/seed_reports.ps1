
$reports = @(
    @{ id = "vessel_rotterdam_001";     speed =  5.2; draft =  9.1; heading =  45; fuel = 180 },
    @{ id = "vessel_rotterdam_002";     speed = 12.0; draft = 11.5; heading = 180; fuel = 290 },
    @{ id = "vessel_amsterdam_001";     speed = 18.4; draft = 10.0; heading = 274; fuel = 410 },
    @{ id = "vessel_hamburg_001";       speed = 25.0; draft =  9.5; heading =  90; fuel = 520 },
    @{ id = "vessel_hamburg_002";       speed =  7.5; draft =  6.0; heading = 200; fuel = 150 },
    @{ id = "vessel_bremerhaven_001";   speed = 14.2; draft =  9.0; heading = 110; fuel = 340 },
    @{ id = "vessel_wilhelmshaven_001"; speed = 20.1; draft = 11.0; heading = 330; fuel = 480 },
    @{ id = "vessel_gdansk_001";        speed =  9.0; draft =  8.7; heading =  60; fuel = 220 },
    @{ id = "vessel_gdansk_002";        speed = 13.5; draft = 10.2; heading = 150; fuel = 310 },
    @{ id = "vessel_gdynia_001";        speed = 19.0; draft =  6.5; heading = 240; fuel = 430 },
    @{ id = "vessel_szczecin_001";      speed = 28.0; draft = 10.8; heading =  15; fuel = 600 },
    @{ id = "vessel_copenhagen_001";    speed =  4.0; draft =  9.2; heading = 175; fuel = 140 },
    @{ id = "vessel_aarhus_001";        speed = 11.0; draft =  9.5; heading = 295; fuel = 270 },
    @{ id = "vessel_esbjerg_001";       speed = 17.0; draft = 10.5; heading =  80; fuel = 390 },
    @{ id = "vessel_aalborg_001";       speed = 23.5; draft = 11.0; heading = 130; fuel = 540 }
)

foreach ($r in $reports) {
    $body = @{
        vessel_id = $r.id
        readings  = @{
            speed_knots   = $r.speed
            draft_m       = $r.draft
            heading_deg   = $r.heading
            fuel_rate_lph = $r.fuel
        }
    } | ConvertTo-Json

    try {
        $resp = Invoke-RestMethod -Uri http://localhost:8000/report `
                                  -Method Post `
                                  -ContentType "application/json" `
                                  -Body $body
        Write-Host ("OK   {0,-28} speed={1,5} -> {2}" -f $r.id, $r.speed, $resp.status)
    }
    catch {
        Write-Host ("FAIL {0,-28} {1}" -f $r.id, $_.Exception.Message) -ForegroundColor Red
    }
}

Write-Host ""
Write-Host "Now visit:" -ForegroundColor Cyan
Write-Host "  http://localhost:8000/status"
Write-Host "  http://localhost:8000/map"