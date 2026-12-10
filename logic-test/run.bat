@echo off
rem Compiles the pure game rules + probe with plain javac and runs it. Exit code 0 = pass.
rem Uses JDK from the JDK environment variable, else javac/java on PATH.
setlocal
cd /d "%~dp0"
set "JAVAC=javac"
set "JAVA=java"
if defined JDK set "JAVAC=%JDK%\bin\javac.exe"
if defined JDK set "JAVA=%JDK%\bin\java.exe"
if exist out rmdir /s /q out
"%JAVAC%" -encoding UTF-8 -d out "..\p\core\src\ardash\lato\meta\Rules.java" "..\p\core\src\ardash\lato\meta\SaveStore.java" "..\p\core\src\ardash\lato\meta\SaveSchema.java" "..\p\core\src\ardash\lato\meta\Wallet.java" "..\p\core\src\ardash\lato\meta\PowerUps.java" "..\p\core\src\ardash\lato\meta\Treasures.java" "..\p\core\src\ardash\lato\meta\Garage.java" "..\p\core\src\ardash\lato\meta\Shop.java" "..\p\core\src\ardash\lato\meta\DailyGift.java" "..\p\core\src\ardash\lato\meta\RunGoal.java" "..\p\core\src\ardash\lato\meta\Weekly.java" "..\p\core\src\ardash\lato\meta\World.java" "..\p\core\src\ardash\lato\meta\Season.java" "..\p\core\src\ardash\lato\meta\Events.java" "..\p\core\src\ardash\lato\meta\Journey.java" "..\p\core\src\ardash\lato\meta\Revive.java" LogicProbe.java || exit /b 1
"%JAVA%" -cp out LogicProbe
exit /b %ERRORLEVEL%
