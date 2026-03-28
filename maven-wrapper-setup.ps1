$ErrorActionPreference = "Stop"

$uri = "https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper-distribution/3.3.4/maven-wrapper-distribution-3.3.4-only-script.zip"
$zipFile = Join-Path -Path (Get-Location).Path -ChildPath "maven-wrapper-distribution-3.3.4-only-script.zip"
$destDir = (Get-Location).Path

Write-Host "Downloading Maven Wrapper distribution..."
Invoke-WebRequest -Uri $uri -OutFile $zipFile

Write-Host "Extracting wrapper files..."
Expand-Archive -Force $zipFile -DestinationPath $destDir

Write-Host "Cleaning up zip..."
Remove-Item -Force $zipFile

Write-Host "Maven Wrapper setup complete."

