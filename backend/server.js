require('dotenv').config();
const express = require('express');
const crypto = require('crypto');
const cors = require('cors');

const app = express();
app.use(express.json());
app.use(cors());

// Server-Side PayHere Sandbox Merchant Secret
const PAYHERE_MERCHANT_SECRET = process.env.PAYHERE_MERCHANT_SECRET;

function getMd5(input) {
    return crypto.createHash('md5').update(input).digest('hex');
}

/**
 * PayHere Security Hash Formula:
 * uppercase( md5( merchant_id + order_id + amount_formatted + currency + uppercase(md5(merchant_secret)) ) )
 */
app.post('/generate-hash', (req, res) => {
    try {
        const { merchant_id, order_id, amount, currency } = req.body;

        if (!merchant_id || !order_id || !amount) {
            return res.status(400).json({ error: "Missing required parameters: merchant_id, order_id, amount" });
        }

        const curr = currency || "LKR";
        const formattedAmount = parseFloat(amount).toFixed(2);
        const hashedSecret = getMd5(PAYHERE_MERCHANT_SECRET).toUpperCase();
        const rawString = merchant_id + order_id + formattedAmount + curr + hashedSecret;
        const finalHash = getMd5(rawString).toUpperCase();

        console.log(`[PayHere Hash Generated] Order: ${order_id} | Amount: ${formattedAmount} ${curr} | Hash: ${finalHash}`);

        return res.json({
            status: "success",
            merchant_id: merchant_id,
            order_id: order_id,
            amount: formattedAmount,
            currency: curr,
            hash: finalHash
        });
    } catch (err) {
        console.error("Error generating PayHere hash:", err);
        return res.status(500).json({ error: "Internal server error" });
    }
});

const PORT = process.env.PORT || 8080;
app.listen(PORT, () => {
    console.log(`PayHere Sandbox Hash Server running securely at http://localhost:${PORT}`);
    console.log(`Android Emulator Endpoint: http://10.0.2.2:${PORT}/generate-hash`);
});
