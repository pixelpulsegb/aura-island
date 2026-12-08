package app.auraisland.shizuku;

interface IShizukuShellService {
    void destroy() = 16777114;
    String exec(String command) = 1;
}
