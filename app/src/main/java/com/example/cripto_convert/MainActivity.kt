package com.example.cripto_convert

import android.os.Bundle
import android.text.TextUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var etAmount: EditText
    private lateinit var spinnerFrom: Spinner
    private lateinit var spinnerTo: Spinner
    private lateinit var btnConvert: Button
    private lateinit var tvResult: TextView
    private lateinit var tvFeed: TextView
    private lateinit var tvBrand: TextView

    private val cryptoCoins = listOf("bitcoin", "ethereum", "cardano", "dogecoin")
    private val fiatCoins = listOf("usd", "eur", "brl")
    private val allCoins = cryptoCoins + fiatCoins

    private var prices: MutableMap<String, Double> = mutableMapOf() // preços em USD

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- Vincular views ---
        etAmount = findViewById(R.id.etAmount)
        spinnerFrom = findViewById(R.id.spinnerFrom)
        spinnerTo = findViewById(R.id.spinnerTo)
        btnConvert = findViewById(R.id.btnConvert)
        tvResult = findViewById(R.id.tvResult)
        tvFeed = findViewById(R.id.tvFeed)
        tvBrand = findViewById(R.id.tvBrand)

        tvBrand.text = "Desenvolvido por Adenilson"

        // --- Spinner com todas moedas ---
        val displayNames = allCoins.map { it.uppercase() }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, displayNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerFrom.adapter = adapter
        spinnerTo.adapter = adapter

        // --- Botão Converter ---
        btnConvert.setOnClickListener {
            val amountStr = etAmount.text.toString()
            if (amountStr.isEmpty()) {
                Toast.makeText(this, "Digite um valor", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountStr.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                Toast.makeText(this, "Digite um valor válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fromCoin = allCoins.getOrNull(spinnerFrom.selectedItemPosition) ?: return@setOnClickListener
            val toCoin = allCoins.getOrNull(spinnerTo.selectedItemPosition) ?: return@setOnClickListener

            val fromPrice = prices[fromCoin] ?: 1.0
            val toPrice = prices[toCoin] ?: 1.0

            val result = (amount * fromPrice) / toPrice
            tvResult.text = "Resultado: %.6f ${toCoin.uppercase()}".format(result)
        }

        // --- Buscar preços ao iniciar ---
        fetchPrices()
    }

    private fun fetchPrices() {
        lifecycleScope.launch {
            try {
                val ids = cryptoCoins.joinToString(",")
                val vsCurrencies = fiatCoins.joinToString(",")
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.api.getPrices(ids, vsCurrencies)
                }

                prices.clear()

                // --- Criptomoedas em USD ---
                cryptoCoins.forEach { coin ->
                    prices[coin] = response[coin]?.get("usd") ?: 0.0
                }

                // --- Moedas fiduciárias em relação ao USD ---
                fiatCoins.forEach { fiat ->
                    prices[fiat] = when (fiat) {
                        "usd" -> 1.0
                        "eur" -> response["bitcoin"]?.get("eur")?.let { usdPrice -> prices["bitcoin"]!! / usdPrice } ?: 1.0
                        "brl" -> response["bitcoin"]?.get("brl")?.let { usdPrice -> prices["bitcoin"]!! / usdPrice } ?: 1.0
                        else -> 1.0
                    }
                }

                // --- Atualizar feed ---
                val feedText = allCoins.joinToString("   ") { coin ->
                    "${coin.uppercase()}: %.2f USD".format(prices[coin])
                }
                tvFeed.text = feedText
                tvFeed.isSelected = true
                tvFeed.setSingleLine(true)
                tvFeed.ellipsize = TextUtils.TruncateAt.MARQUEE
                tvFeed.marqueeRepeatLimit = -1

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@MainActivity, "Erro ao buscar preços", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
