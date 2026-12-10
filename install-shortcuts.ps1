# Puts a Sniply shortcut on the Desktop and in the Start Menu.
# Run once:  powershell -ExecutionPolicy Bypass -File install-shortcuts.ps1

$here = $PSScriptRoot
# pythonw is Python without the black console window.
$pythonw = (Get-Command pythonw -ErrorAction Stop).Source
$shell = New-Object -ComObject WScript.Shell

foreach ($folder in @([Environment]::GetFolderPath('Desktop'), [Environment]::GetFolderPath('Programs'))) {
    # The app was called ytclip before; drop that old shortcut.
    Remove-Item (Join-Path $folder 'ytclip.lnk') -ErrorAction SilentlyContinue
    $link = $shell.CreateShortcut((Join-Path $folder 'Sniply.lnk'))
    $link.TargetPath = $pythonw
    $link.Arguments = '"' + (Join-Path $here 'app.py') + '"'
    $link.WorkingDirectory = $here
    $link.IconLocation = Join-Path $here 'web\icon.ico'
    $link.Description = 'Clip YouTube videos and save Instagram posts'
    $link.Save()
    Write-Host "Created $($link.FullName)"
}
