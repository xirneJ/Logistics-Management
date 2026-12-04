Set fso = CreateObject("Scripting.FileSystemObject")
Set sh = CreateObject("WScript.Shell")
logFile = sh.ExpandEnvironmentStrings("%TEMP%\logistics-tunnel.log")
sh.CurrentDirectory = "C:\Windows\System32"
sh.Run "cmd /c ""C:\Windows\System32\OpenSSH\ssh.exe"" -o StrictHostKeyChecking=no -o ServerAliveInterval=30 -o ExitOnForwardFailure=yes -R 80:127.0.0.1:8080 nokey@localhost.run > """ & logFile & """ 2>&1", 0, False
