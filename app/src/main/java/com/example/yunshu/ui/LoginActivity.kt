package com.example.yunshu.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.yunshu.R
import com.example.yunshu.data.Prefs
import com.example.yunshu.databinding.ActivityLoginBinding
import com.example.yunshu.net.Repo
import kotlinx.coroutines.launch

/**
 * 登录页：Activity 生命周期 + Intent 跳转 + SharedPreferences 记住账号。
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 已登录过就直接进工作台（保留登录态）
        if (Prefs.isLoggedIn(this)) {
            goMain()
            return
        }

        binding.etServer.setText(Prefs.server(this))
        binding.etUsername.setText(Prefs.username(this).ifBlank { "employee01" })

        binding.btnLogin.setOnClickListener { doLogin() }
    }

    private fun doLogin() {
        val server = binding.etServer.text?.toString()?.trim().orEmpty()
        val username = binding.etUsername.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        when {
            server.isEmpty() -> return toast(getString(R.string.tip_server_required))
            !server.startsWith("http") -> return toast(getString(R.string.tip_server_format))
            username.isEmpty() || password.isEmpty() -> return toast(getString(R.string.hint_username))
        }

        Prefs.setServer(this, server)
        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = getString(R.string.common_loading)

        lifecycleScope.launch {
            try {
                Repo.login(this@LoginActivity, username, password)
                toast(getString(R.string.tip_login_success))
                goMain()
            } catch (e: Exception) {
                toast(e.message ?: getString(R.string.common_network_error))
            } finally {
                binding.btnLogin.isEnabled = true
                binding.btnLogin.text = getString(R.string.action_login)
            }
        }
    }

    private fun goMain() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        )
        finish()
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}