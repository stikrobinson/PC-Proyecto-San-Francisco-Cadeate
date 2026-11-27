package ec.edu.espol.cadeate.ui.auth

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.databinding.ActivityRegistroBinding
import ec.edu.espol.cadeate.domain.model.ErrorAuth
import ec.edu.espol.cadeate.ui.main.MainActivity
import ec.edu.espol.cadeate.util.SesionManager

class RegistroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistroBinding
    private val viewModel: RegistroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistroBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnCrearCuenta.setOnClickListener { crearCuenta() }
        binding.etCodigo.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                crearCuenta()
                true
            } else {
                false
            }
        }
        binding.tvIngresar.setOnClickListener { finish() }

        viewModel.estado.observe(this) { render(it) }
    }

    private fun crearCuenta() {
        binding.tilNombre.error = null
        binding.tilTelefono.error = null
        binding.tilCodigo.error = null
        viewModel.crearCuenta(
            binding.etNombre.text?.toString().orEmpty(),
            binding.etTelefono.text?.toString().orEmpty(),
            binding.etCodigo.text?.toString().orEmpty()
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
                    ErrorAuth.NOMBRE_INVALIDO -> binding.tilNombre.error = mensaje
                    ErrorAuth.TELEFONO_INVALIDO,
                    ErrorAuth.TELEFONO_YA_REGISTRADO -> binding.tilTelefono.error = mensaje
                    ErrorAuth.CODIGO_VACIO,
                    ErrorAuth.CODIGO_INVALIDO -> binding.tilCodigo.error = mensaje
                    else -> Snackbar.make(binding.root, mensaje, Snackbar.LENGTH_LONG).show()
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
        binding.btnCrearCuenta.isEnabled = !cargando
        binding.btnCrearCuenta.setText(if (cargando) R.string.creando else R.string.crear_cuenta)
    }
}
