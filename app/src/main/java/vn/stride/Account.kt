package vn.stride

import android.content.Context
import android.util.Base64
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import java.security.*
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.*

fun Context.accounts()=getSharedPreferences("accounts",Context.MODE_PRIVATE)
fun Context.owner()=accounts().getString("active",null)

fun Context.character(email:String):String =
    if(email=="guest") "bạn" else accounts().getString("name:$email",null) ?: email.substringBefore('@')

fun Context.authenticate(email:String,password:String,register:Boolean,name:String=""):String? {
    if(register && name.trim().length !in 1..32)return "Nhập tên nhân vật từ 1 đến 32 ký tự"
    val prefs=accounts()
    val saved=prefs.getString("user:$email",null)
    if(register && saved!=null)return "Email đã được đăng ký trên máy"
    val salt=saved?.substringBefore(':')?.let { Base64.decode(it,0) } ?: ByteArray(16).also { SecureRandom().nextBytes(it) }
    val hash=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(password.toCharArray(),salt,210000,256)).encoded
    val edit=prefs.edit()
    if(register){
        val value=Base64.encodeToString(salt,2)+":"+Base64.encodeToString(hash,2)
        edit.putString("user:$email",value).putString("name:$email",name.trim())
    } else if(saved==null || !MessageDigest.isEqual(hash,Base64.decode(saved.substringAfter(':'),0)))return "Email hoặc mật khẩu chưa đúng"
    return if(edit.putString("active",email).commit()) null else "Không lưu được tài khoản"
}

@Composable fun Access(context:Context,enter:(String)->Unit) {
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    val title=if(register)"Đăng ký" else "Đăng nhập"
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp,Alignment.CenterVertically)){
        Image(androidx.compose.ui.res.painterResource(R.drawable.runner),null,Modifier.size(86.dp))
        Heading("My runner")
        Text("Tài khoản chỉ lưu trên máy này")
        if(register) OutlinedTextField(name,{if(it.length<=32)name=it},Modifier.fillMaxWidth(),
            label={Text("Tên nhân vật")},singleLine=true,enabled=!busy)
        OutlinedTextField(email,{email=it},Modifier.fillMaxWidth(),label={Text("Email")},singleLine=true)
        OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),label={Text("Mật khẩu")},singleLine=true,visualTransformation=PasswordVisualTransformation())
        if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.tertiary)
        Button({
            val user=email.trim().lowercase()
            val secret=password
            val display=name.trim()
            if(!android.util.Patterns.EMAIL_ADDRESS.matcher(user).matches() || secret.length<8)error="Nhập email hợp lệ và mật khẩu từ 8 ký tự"
            else {
                busy=true
                scope.launch {
                    val issue=withContext(Dispatchers.IO){context.authenticate(user,secret,register,display)}
                    busy=false
                    if(issue==null)enter(user) else error=issue
                }
            }
        },Modifier.fillMaxWidth().height(54.dp),enabled=!busy){ Text(if(busy)"Đang xử lý…" else title,fontSize=19.sp) }
        TextButton({register=!register;error="";password=""},enabled=!busy){Text(if(register)"Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký")}
        TextButton({context.accounts().edit().putString("active","guest").apply();enter("guest")},enabled=!busy){Text("Tiếp tục với tư cách khách")}
    }
}
