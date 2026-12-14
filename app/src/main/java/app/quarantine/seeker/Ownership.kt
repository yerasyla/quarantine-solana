package app.quarantine.seeker

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.google.crypto.tink.subtle.Ed25519Verify
import com.solanamobile.seekerconnect.*
import com.solanamobile.seekerconnect.android.*
import com.solanamobile.seekerconnect.compose.*
import kotlinx.coroutines.*
import java.util.UUID

// MWA sign_messages appends one 64-byte signature per requested signer.
// Some mobile wallets return just the signature. Accept either for a single signer,
// and verify only against the original challenge and the connected account.
internal fun verifyWalletProof(publicKey: ByteArray, challenge: ByteArray, payload: ByteArray): ByteArray {
    val signature = if (payload.size == 64) payload else {
        require(payload.size == challenge.size + 64 && payload.copyOf(challenge.size).contentEquals(challenge))
        payload.copyOfRange(challenge.size, payload.size)
    }
    Ed25519Verify(publicKey).verify(signature, challenge)
    return signature
}

class Ownership(app: Application) : AndroidViewModel(app) {
    val dialogs = SeekerConnectDialogState()
    private val wallet = SeekerConnect(
        SeekerConnectConfig(identity = DappIdentity("Quarantine", "https://github.com/yerasyla/quarantine-solana"),
            chain = "solana:mainnet"), MwaSeekerLink(app), SharedPreferencesAuthorizationCache(app), dialogs)
    var busy by mutableStateOf(false)
    var connected by mutableStateOf<String?>(null)
    var verified by mutableStateOf<String?>(null)
    var error by mutableStateOf(false)

    fun verify(host: ComponentActivity, use: (String) -> Unit) {
        if (busy) return
        busy = true
        error = false
        verified = null
        viewModelScope.launch {
            try {
                val address = connected
                if (address == null) {
                    connected = wallet.connect(host).accounts.first().address
                    return@launch
                }
                val challenge = "Quarantine: verify my wallet locally. No transaction or spending permission.\nWallet $address\nNonce ${UUID.randomUUID()}".encodeToByteArray()
                val payload = wallet.signMessages(host, listOf(address), listOf(challenge)).single()
                verifyWalletProof(Base58.decode(address), challenge, payload)
                verified = address
                use(address)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = true
            } finally {
                if (verified != null || error) connected = null
                if (connected == null) withContext(NonCancellable) { runCatching { withTimeout(4000) { wallet.disconnect() } } }
                busy = false
            }
        }
    }
}

@Composable fun VerifyMine(use: (String) -> Unit) {
    val vm = viewModel<Ownership>()
    val host = LocalContext.current as ComponentActivity
    SeekerConnectDialogs(vm.dialogs)
    Action(if (vm.busy) "Waiting for wallet…" else if (vm.connected != null) "Sign message to verify" else "Connect my wallet", false) {
        vm.verify(host, use)
    }
    vm.connected?.let { Copy("Verify ${it.short()} on this device. No transaction or spending permission.") }
    vm.verified?.let { Copy("Ownership verified locally · ${it.short()}", lime) }
    if (vm.error) Copy("Verification cancelled or unavailable. Try a compatible Solana wallet.", amber)
}
