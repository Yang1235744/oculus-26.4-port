$base = "C:\Users\杨子琪\TraeWork\oculus26"
$run = "$base\build26\run"
$jdk = "$base\jdk25\jdk-25.0.5.1+2"
$cp = @()
$cp += (Get-ChildItem "$run\libraries" -Recurse -Filter *.jar | ForEach-Object { $_.FullName })
$cp += (Get-ChildItem "$base\build26\mc-libs" -Filter *.jar | ForEach-Object { $_.FullName })
$cp += "$base\build26\client-26.4-patched.jar"
$cp += "$base\build26\libs\neoforge-26.4.0.0-beta-universal.jar"
$cp += "$run\fmlcompat.jar"
$cpStr = $cp -join ';'
$jargs = @(
 "-Xmx2G",
 "--add-opens", "java.base/java.lang.invoke=ALL-UNNAMED",
 "--add-exports", "jdk.naming.dns/com.sun.jndi.dns=java.naming",
 "-cp", $cpStr,
 "net.neoforged.fml.startup.Client",
 "--fml.neoForgeVersion", "26.4.0.0-beta",
 "--fml.mcVersion", "26.4",
 "--gameDir", $run,
 "--assetsDir", "$run\assets",
 "--assetIndex", "36",
 "--version", "26.4",
 "--username", "Dev",
 "--uuid", "00000000000000000000000000000001",
 "--accessToken", "0",
 "--width", "1280",
 "--height", "720"
)
Push-Location $run
& "$jdk\bin\java.exe" @jargs 2>&1 | Out-File "$run\logs\launch.log" -Encoding UTF8
Pop-Location
