/* Lanceur Windows de 6TM : démarre le Java fourni (runtime\bin\javaw.exe) sur app\6TM.jar.
   Compilation : x86_64-w64-mingw32-windres 6TM.rc -O coff -o 6TM.res
                 x86_64-w64-mingw32-gcc -O2 -municode -mwindows launcher.c 6TM.res -o 6TM.exe */
#include <windows.h>
#include <wchar.h>

int WINAPI wWinMain(HINSTANCE h, HINSTANCE p, LPWSTR args, int show) {
    wchar_t dir[MAX_PATH], java[MAX_PATH], jar[MAX_PATH];
    GetModuleFileNameW(NULL, dir, MAX_PATH);
    wchar_t *s = wcsrchr(dir, L'\\');
    if (s) *s = 0;
    swprintf(java, MAX_PATH, L"%ls\\runtime\\bin\\javaw.exe", dir);
    swprintf(jar, MAX_PATH, L"%ls\\app\\6TM.jar", dir);
    if (GetFileAttributesW(java) == INVALID_FILE_ATTRIBUTES || GetFileAttributesW(jar) == INVALID_FILE_ATTRIBUTES) {
        MessageBoxW(NULL, L"Impossible de démarrer 6TM.\n\nVérifie que les dossiers « runtime » et « app » sont bien à côté de 6TM.exe (ne déplace pas 6TM.exe seul).", L"6TM", MB_ICONERROR);
        return 1;
    }
    size_t n = wcslen(java) + wcslen(jar) + wcslen(args) + 128;
    wchar_t *cmd = (wchar_t *)HeapAlloc(GetProcessHeap(), 0, n * sizeof(wchar_t));
    swprintf(cmd, n, L"\"%ls\" -Dfile.encoding=UTF-8 -Dsun.java2d.d3d=false -jar \"%ls\" %ls", java, jar, args);
    STARTUPINFOW si; PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof si); si.cb = sizeof si; ZeroMemory(&pi, sizeof pi);
    if (!CreateProcessW(NULL, cmd, NULL, NULL, FALSE, 0, NULL, dir, &si, &pi)) {
        MessageBoxW(NULL, L"Impossible de démarrer Java (runtime\\bin\\javaw.exe).", L"6TM", MB_ICONERROR);
        return 1;
    }
    CloseHandle(pi.hThread); CloseHandle(pi.hProcess);
    return 0;
}
