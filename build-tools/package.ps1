$ErrorActionPreference = "Stop"
$base = "C:\Users\杨子琪\TraeWork\oculus26"
$stage = "$base\build26\stage"
$res = "$base\iris-src\common\src\main\resources"
$nfres = "$base\iris-src\neoforge\src\main\resources"
$out = "$base\build26\out"
Remove-Item $stage -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item $out -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $stage, $out | Out-Null

Copy-Item "$base\build26\classes\*" $stage -Recurse -Force

$exclude = @("fabric.mod.json", "iris.accesswidener")
Get-ChildItem $res -Recurse -File | ForEach-Object {
    if ($exclude -contains $_.Name) { return }
    $rel = $_.FullName.Substring($res.Length + 1)
    $dst = Join-Path $stage $rel
    New-Item -ItemType Directory -Force -Path (Split-Path $dst) | Out-Null
    Copy-Item $_.FullName $dst -Force
}

New-Item -ItemType Directory -Force -Path "$stage\assets\oculus" | Out-Null
Copy-Item "$stage\assets\iris\lang" "$stage\assets\oculus\lang" -Recurse -Force

Copy-Item "$nfres\mixins.iris.forge.json" "$stage\mixins.iris.forge.json" -Force
Copy-Item "$nfres\interface_injections.json" "$stage\META-INF\interface_injections.json" -Force
Copy-Item "$nfres\META-INF\accesstransformer.cfg" "$stage\META-INF\accesstransformer.cfg" -Force
New-Item -ItemType Directory -Force -Path "$stage\META-INF\services" | Out-Null
Copy-Item "$nfres\META-INF\services\net.irisshaders.iris.platform.IrisPlatformHelpers" "$stage\META-INF\services\" -Force
Copy-Item "$base\build26\neoforge.mods.toml" "$stage\META-INF\neoforge.mods.toml" -Force

$libs = @("glsl-transformer-3.0.0-pre3.jar", "jcpp-1.4.14.jar", "antlr4-runtime-4.13.1.jar")
$tmp = "$base\build26\shade-tmp"
Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
foreach ($l in $libs) {
    $p = Get-ChildItem "$base\build26\libs" -Filter $l | Select-Object -First 1
    if (-not $p) { Write-Output "MISSING $l"; continue }
    New-Item -ItemType Directory -Force -Path $tmp | Out-Null
    Push-Location $tmp
    & "$base\jdk25\jdk-25.0.5.1+2\bin\jar.exe" xf $p.FullName
    Pop-Location
    Get-ChildItem $tmp -Recurse -File | ForEach-Object {
        $rel = $_.FullName.Substring($tmp.Length + 1)
        if ($rel -like "META-INF\*") { return }
        $dst = Join-Path $stage $rel
        New-Item -ItemType Directory -Force -Path (Split-Path $dst) | Out-Null
        Copy-Item $_.FullName $dst -Force
    }
    Remove-Item $tmp -Recurse -Force
}

$mf = "$base\build26\manifest.txt"
Set-Content -Path $mf -Value "Manifest-Version: 1.0`r`nMain-Class: net.irisshaders.iris.LaunchWarn`r`n" -Encoding ASCII
$jarOut = "$out\oculus-neoforge-1.0.0-mc26.4.jar"
Push-Location $stage
& "$base\jdk25\jdk-25.0.5.1+2\bin\jar.exe" --create --file $jarOut --manifest $mf -C $stage .
Pop-Location
Get-Item $jarOut | Select-Object Name, Length
