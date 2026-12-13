$ErrorActionPreference = "Continue"
$base = "C:\Users\杨子琪\TraeWork\oculus26"
$jdk = "$base\jdk25\jdk-25.0.5.1+2"
$cp = @((Get-Content "$base\build26\cplist.txt")) + @("build26\client-26.4-widened.jar", "iris-src\DHApi.jar", "build26\stub-classes")
$cpStr = $cp -join ';'
Remove-Item "$base\build26\classes" -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path "$base\build26\classes" | Out-Null
Push-Location $base
& "$jdk\bin\javac.exe" "-J-Duser.language=en" "-J-Duser.country=US" "-d" "build26\classes" "-encoding" "UTF-8" "--release" "25" "-nowarn" "-Xmaxerrs" "400" "-cp" $cpStr "@build26\sources.txt" 2>&1 | Out-File "$base\build26\javac.log" -Encoding UTF8
$code = $LASTEXITCODE
Pop-Location
Write-Output "javac exit=$code"

