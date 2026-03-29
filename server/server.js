/**
 * Серверная часть для приёма платежей через ЮКассу.
 *
 * Два варианта деплоя:
 *   1. Firebase Cloud Functions (рекомендуется)
 *   2. Отдельный Node.js сервер (Express)
 *
 * Этот файл — пример на Express. Для Cloud Functions
 * оберните роуты в functions.https.onRequest().
 *
 * Установка:
 *   npm init -y
 *   npm install express @yookassa/sdk uuid cors
 *
 * Запуск:
 *   YOOKASSA_SHOP_ID=123456 YOOKASSA_SECRET_KEY=test_xxx node server.js
 */

const express = require("express");
const { YooCheckout } = require("@yookassa/sdk");
const { v4: uuidv4 } = require("uuid");
const cors = require("cors");

const app = express();
app.use(cors());
app.use(express.json());

// ══════════════════════════════════════════════
// КОНФИГУРАЦИЯ ЮКАССЫ
// ══════════════════════════════════════════════
const checkout = new YooCheckout({
    shopId: process.env.YOOKASSA_SHOP_ID || "YOUR_SHOP_ID",
    secretKey: process.env.YOOKASSA_SECRET_KEY || "YOUR_SECRET_KEY",
});

// Хранилище подписок (в продакшене — база данных)
const subscriptions = new Map();

/**
 * POST /api/create-payment
 *
 * Тело запроса:
 * {
 *   "payment_token": "pt-xxx...",
 *   "amount": "199.00",
 *   "currency": "RUB",
 *   "description": "LoveSketch ПОЛНЫЙ",
 *   "save_payment_method": true,
 *   "user_id": "firebase_uid"
 * }
 *
 * Ответ:
 * {
 *   "status": "succeeded" | "pending",
 *   "payment_id": "xxx",
 *   "confirmation_url": "https://..."  // только при pending (3DS)
 * }
 */
app.post("/api/create-payment", async (req, res) => {
    try {
        const {
            payment_token,
            amount,
            currency,
            description,
            save_payment_method,
            user_id,
        } = req.body;

        if (!payment_token) {
            return res.status(400).json({ error: "payment_token is required" });
        }

        // Создаём платёж через API ЮКассы
        const idempotenceKey = uuidv4();
        const payment = await checkout.createPayment(
            {
                amount: {
                    value: amount || "199.00",
                    currency: currency || "RUB",
                },
                payment_token: payment_token,
                confirmation: {
                    type: "redirect",
                    return_url: "lovesketch://payment-return",
                },
                capture: true, // Автоматический захват средств
                save_payment_method: save_payment_method || false,
                description: description || "LoveSketch подписка",
                metadata: {
                    user_id: user_id || "",
                    product: "lovesketch_full",
                },
            },
            idempotenceKey
        );

        console.log("Payment created:", payment.id, payment.status);

        // Если платёж успешен — активируем подписку
        if (payment.status === "succeeded") {
            if (user_id) {
                subscriptions.set(user_id, {
                    active: true,
                    payment_id: payment.id,
                    payment_method_id: payment.payment_method?.id,
                    created_at: new Date().toISOString(),
                });
            }
        }

        res.json({
            status: payment.status,
            payment_id: payment.id,
            confirmation_url:
                payment.confirmation?.confirmation_url || "",
        });
    } catch (error) {
        console.error("Payment error:", error.message);
        res.status(500).json({ error: error.message });
    }
});

/**
 * GET /api/check-subscription?user_id=xxx
 *
 * Проверяет статус подписки пользователя.
 */
app.get("/api/check-subscription", (req, res) => {
    const { user_id } = req.query;
    const sub = subscriptions.get(user_id);
    res.json({
        active: sub?.active || false,
        payment_id: sub?.payment_id || null,
    });
});

/**
 * POST /api/webhook
 *
 * Вебхук от ЮКассы — уведомления о статусах платежей.
 * Настраивается в личном кабинете ЮКассы:
 *   URL: https://your-server.com/api/webhook
 *   События: payment.succeeded, payment.canceled, refund.succeeded
 */
app.post("/api/webhook", (req, res) => {
    const event = req.body;
    console.log("Webhook event:", event.event, event.object?.id);

    if (event.event === "payment.succeeded") {
        const userId = event.object?.metadata?.user_id;
        if (userId) {
            subscriptions.set(userId, {
                active: true,
                payment_id: event.object.id,
                payment_method_id: event.object.payment_method?.id,
                created_at: new Date().toISOString(),
            });
            console.log(`Subscription activated for user: ${userId}`);
        }
    }

    if (event.event === "payment.canceled") {
        const userId = event.object?.metadata?.user_id;
        if (userId) {
            const sub = subscriptions.get(userId);
            if (sub) sub.active = false;
        }
    }

    res.json({ status: "ok" });
});

/**
 * POST /api/recurring-charge
 *
 * Рекуррентный платёж (автопродление подписки).
 * Вызывается по расписанию (cron) раз в месяц.
 */
app.post("/api/recurring-charge", async (req, res) => {
    const results = [];

    for (const [userId, sub] of subscriptions) {
        if (!sub.active || !sub.payment_method_id) continue;

        try {
            const payment = await checkout.createPayment(
                {
                    amount: { value: "199.00", currency: "RUB" },
                    payment_method_id: sub.payment_method_id,
                    capture: true,
                    description: "LoveSketch — продление подписки",
                    metadata: { user_id: userId, product: "lovesketch_full" },
                },
                uuidv4()
            );

            results.push({
                user_id: userId,
                status: payment.status,
                payment_id: payment.id,
            });
        } catch (error) {
            results.push({
                user_id: userId,
                status: "error",
                error: error.message,
            });
            sub.active = false; // Деактивируем при ошибке
        }
    }

    res.json({ results });
});

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
    console.log(`LoveSketch payment server running on port ${PORT}`);
});
