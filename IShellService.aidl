package com.potatographics.app.shizuku;

interface IShellService {
    void destroy() = 16777114; // зарезервированный id Shizuku
    // Возвращает код выхода; вывод команды кладёт в out[0]
    int exec(String command, out String[] output) = 1;
}
