package com.example.wattnext.network

// Адреса нашого сервера позначок. Різна на платформах:
// ПК бачить сервер як 127.0.0.1, а емулятор Android — як 10.0.2.2 (для емулятора це комп'ютер, на якому він запущений)
expect val serverBaseUrl: String
