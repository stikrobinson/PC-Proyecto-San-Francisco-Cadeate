package ec.edu.espol.cadeate.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.databinding.ActivityLoginBinding
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.ui.main.MainActivity
import ec.edu.espol.cadeate.util.SesionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnIngresar.setOnClickListener { ingresar() }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                ingresar()
                true
            } else {
                false
            }
        }

        binding.tvRegistrarse.setOnClickListener {
            startActivity(Intent(this, RegistroActivity::class.java))
        }

        viewModel.estado.observe(this) {
            render(it)
        }
    }

    private fun ingresar() {
        binding.tilTelefono.error = null
        binding.tilCodigo.error = null

        viewModel.ingresar(
            binding.etTelefono.text?.toString().orEmpty(),
            binding.etCodigo.text?.toString().orEmpty(),
            binding.etPassword.text?.toString().orEmpty()
        )
    }

    private fun render(estado: EstadoAuth) {
        when (estado) {
            EstadoAuth.Inactivo -> setCargando(false)

            EstadoAuth.Cargando -> setCargando(true)

            is EstadoAuth.Exito -> {
                SesionManager(this).guardar(estado.usuario)
                startActivity(MainActivity.crearIntent(this))
                finish()
            }

            is EstadoAuth.Error -> {
                setCargando(false)

                val mensaje = getString(estado.error.mensajeRes())

                when (estado.error) {
                    ErrorAuth.TELEFONO_INVALIDO,
                    ErrorAuth.TELEFONO_NO_REGISTRADO ->
                        binding.tilTelefono.error = mensaje

                    ErrorAuth.CODIGO_VACIO,
                    ErrorAuth.CODIGO_INVALIDO ->
                        binding.tilCodigo.error = mensaje

                    else ->
                        Snackbar.make(
                            binding.root,
                            mensaje,
                            Snackbar.LENGTH_LONG
                        ).show()
                }
            }

            is EstadoAuth.ErrorPersonalizado -> {
                setCargando(false)

                Snackbar.make(
                    binding.root,
                    estado.mensaje,
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setCargando(cargando: Boolean) {
        binding.btnIngresar.isEnabled = !cargando

        binding.btnIngresar.setText(
            if (cargando) R.string.ingresando else R.string.ingresar
        )
    }
}
