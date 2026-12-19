package com.uygulama

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val NeonMavi = Color(0xFF00E5FF)

@Composable
fun AnaEkran(vm: MainViewModel) {
    val context = LocalContext.current

    var saat by remember { mutableStateOf(Utils.anlikSaat()) }
    var pil by remember { mutableIntStateOf(Utils.pilYuzdesi(context)) }
    var wifi by remember { mutableStateOf(Utils.wifiBagliMi(context)) }
    var tokenGizli by remember { mutableStateOf(true) }

    val klasorSecici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) vm.klasorSecildi(uri)
    }
    val tekDosyaSecici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) vm.tekDosyaSecildi(uri)
    }

    LaunchedEffect(Unit) {
        while (true) {
            saat = Utils.anlikSaat()
            pil = Utils.pilYuzdesi(context)
            wifi = Utils.wifiBagliMi(context)
            delay(15_000)
        }
    }

    val bgResId = remember {
        context.resources.getIdentifier("bg_landscape", "drawable", context.packageName)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020813))
    ) {
        val w = maxWidth
        val h = maxHeight

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val hedefOran = 16f / 9f
            val mevcutOran = w / h
            val kutuW = if (mevcutOran > hedefOran) h * hedefOran else w
            val kutuH = if (mevcutOran > hedefOran) h else w / hedefOran

            Box(
                modifier = Modifier
                    .width(kutuW)
                    .height(kutuH)
            ) {
                if (bgResId != 0) {
                    Image(
                        painter = painterResource(id = bgResId),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds
                    )
                }

                // 1. Sağ Üst Canlı Saat, Wi-Fi ve Pil Göstergesi
                Row(
                    modifier = Modifier
                        .offset(x = kutuW * 0.822f, y = kutuH * 0.042f)
                        .width(kutuW * 0.150f)
                        .height(kutuH * 0.046f)
                        .background(Color(0xFF041328), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(saat, color = NeonMavi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Icon(
                        imageVector = if (wifi) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = if (wifi) NeonMavi else Color.Red,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .border(1.dp, NeonMavi, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("$pil", color = NeonMavi, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // 2. SOL MENÜ
                val solX = kutuW * 0.025f
                val solW = kutuW * 0.158f
                val solH = kutuH * 0.056f

                SeffafDokunmaKatmani(
                    modifier = Modifier.offset(x = solX, y = kutuH * 0.554f).width(solW).height(solH),
                    aktifMi = vm.aktifSekme == Sekme.ANA_SAYFA,
                    onClick = { vm.aktifSekme = Sekme.ANA_SAYFA }
                )
                SeffafDokunmaKatmani(
                    modifier = Modifier.offset(x = solX, y = kutuH * 0.644f).width(solW).height(solH),
                    aktifMi = vm.aktifSekme == Sekme.GITHUB,
                    onClick = {
                        vm.aktifSekme = Sekme.GITHUB
                        vm.depolariYenile()
                    }
                )
                SeffafDokunmaKatmani(
                    modifier = Modifier.offset(x = solX, y = kutuH * 0.734f).width(solW).height(solH),
                    aktifMi = vm.aktifSekme == Sekme.AYARLAR,
                    onClick = { vm.aktifSekme = Sekme.AYARLAR }
                )
                SeffafDokunmaKatmani(
                    modifier = Modifier.offset(x = solX, y = kutuH * 0.824f).width(solW).height(solH),
                    aktifMi = vm.aktifSekme == Sekme.HAKKINDA,
                    onClick = { vm.aktifSekme = Sekme.HAKKINDA }
                )

                // 3. SAĞ ANA PANEL İÇERİĞİ
                if (vm.aktifSekme == Sekme.ANA_SAYFA) {
                    // A. "Tabletten Proje Klasörü Seç"
                    SeffafDokunmaKatmani(
                        modifier = Modifier
                            .offset(x = kutuW * 0.240f, y = kutuH * 0.152f)
                            .width(kutuW * 0.704f)
                            .height(kutuH * 0.048f),
                        aktifMi = false,
                        onClick = { klasorSecici.launch(null) }
                    )

                    // B. "Oluşturulacak GitHub Repo (Repo) Adı" Yazı Kutusu
                    Box(
                        modifier = Modifier
                            .offset(x = kutuW * 0.242f, y = kutuH * 0.268f)
                            .width(kutuW * 0.700f)
                            .height(kutuH * 0.048f)
                            .background(
                                if (vm.repoAdi.isNotEmpty()) Color(0xF0051428) else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = vm.repoAdi,
                            onValueChange = { yeniRepo: String -> vm.repoAdi = yeniRepo },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(NeonMavi),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // C1. "Gizli (Private)" Seçimi
                    SeffafDokunmaKatmani(
                        modifier = Modifier
                            .offset(x = kutuW * 0.242f, y = kutuH * 0.382f)
                            .width(kutuW * 0.334f)
                            .height(kutuH * 0.046f),
                        aktifMi = vm.gizliRepoMu,
                        onClick = { vm.gizliRepoMu = true }
                    )

                    // C2. "Herkese Açık (Public)" Seçimi
                    SeffafDokunmaKatmani(
                        modifier = Modifier
                            .offset(x = kutuW * 0.606f, y = kutuH * 0.382f)
                            .width(kutuW * 0.338f)
                            .height(kutuH * 0.046f),
                        aktifMi = !vm.gizliRepoMu,
                        onClick = { vm.gizliRepoMu = false }
                    )

                    // D. "Tüm Projeyi GitHub'a Gönder" Butonu + Dosya Sayacı
                    Box(
                        modifier = Modifier
                            .offset(x = kutuW * 0.242f, y = kutuH * 0.455f)
                            .width(kutuW * 0.702f)
                            .height(kutuH * 0.042f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.topluYuklemeOnayiIste() },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (vm.tarananDosyalar.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .background(Color(0xE605162E), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${vm.tarananDosyalar.size} Dosya Hazır",
                                    color = NeonMavi,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // E. "1. GitHub Erişim Anahtarı (Token)" Yazı Kutusu
                    Row(
                        modifier = Modifier
                            .offset(x = kutuW * 0.242f, y = kutuH * 0.554f)
                            .width(kutuW * 0.700f)
                            .height(kutuH * 0.046f)
                            .background(
                                if (vm.token.isNotEmpty()) Color(0xF0051428) else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = vm.token,
                            onValueChange = { yeniToken: String ->
                                vm.token = yeniToken
                                vm.tokenKaydetVeTestEt(yeniToken)
                            },
                            singleLine = true,
                            visualTransformation = if (tokenGizli) PasswordVisualTransformation() else VisualTransformation.None,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(NeonMavi),
                            modifier = Modifier.weight(1f)
                        )
                        if (vm.token.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable { tokenGizli = !tokenGizli },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tokenGizli) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = NeonMavi,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    // F. "Düzeltilmiş Tek Dosya Seç" Şeffaf Katmanı
                    SeffafDokunmaKatmani(
                        modifier = Modifier
                            .offset(x = kutuW * 0.242f, y = kutuH * 0.772f)
                            .width(kutuW * 0.702f)
                            .height(kutuH * 0.044f),
                        aktifMi = vm.tekGuncellenecekDosya != null,
                        onClick = { tekDosyaSecici.launch(arrayOf("*/*")) }
                    )

                    // G. ALT DURUM PANELİ: Sol tarafta Durum Yazısı ("Hazır" / aktif bilgi), sağ tarafta Canlı İlerleme Çubuğu + Yüzde
                    Row(
                        modifier = Modifier
                            .offset(x = kutuW * 0.236f, y = kutuH * 0.870f)
                            .width(kutuW * 0.712f)
                            .height(kutuH * 0.072f)
                            .background(Color(0xFF041022), RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.58f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = NeonMavi,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "İşlem Durumu",
                                    color = Color(0xFFB2EBF2),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = vm.durumMesaji,
                                color = NeonMavi,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.weight(0.42f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF071D38))
                                    .border(1.dp, NeonMavi.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                                    .padding(1.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(vm.ilerleme.coerceIn(0f, 1f))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(NeonMavi)
                                )
                            }
                            val yuzde = (vm.ilerleme.coerceIn(0f, 1f) * 100).toInt()
                            Text(
                                text = "%$yuzde",
                                color = if (yuzde > 0) NeonMavi else Color(0x8080D8FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .offset(x = kutuW * 0.218f, y = kutuH * 0.140f)
                            .width(kutuW * 0.750f)
                            .height(kutuH * 0.795f),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xF2051428),
                        border = BorderStroke(1.dp, NeonMavi.copy(alpha = 0.55f))
                    ) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            when (vm.aktifSekme) {
                                Sekme.GITHUB -> GitHubSekmesiIcerik(vm)
                                Sekme.AYARLAR -> AyarlarSekmesiIcerik(vm)
                                Sekme.HAKKINDA -> HakkindaSekmesiIcerik()
                                else -> {}
                            }
                        }
                    }
                }
            }
        }

        // Zorunlu Yükleme Öncesi Onay Penceresi
        vm.onayPenceresi?.let { onay ->
            AlertDialog(
                onDismissRequest = { vm.onayiKapat() },
                containerColor = Color(0xFF091B34),
                titleContentColor = NeonMavi,
                textContentColor = Color.White,
                title = {
                    Text(onay.baslik, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(onay.aciklama)
                        HorizontalDivider(color = NeonMavi.copy(alpha = 0.4f))
                        Text("• Hedef Repo: ${onay.repoAdi}", fontWeight = FontWeight.Bold, color = NeonMavi)
                        Text("• Görünürlük: ${if (onay.gizliMi) "Gizli (Private)" else "Herkese Açık (Public)"}")
                        Text("• Yüklenecek Dosya: ${onay.dosyaSayisi} adet")
                        if (onay.tekDosyaMi) {
                            Text("• Hedef Yol: ${vm.hedefDosyaYolu}", color = Color(0xFF80D8FF), fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { vm.yuklemeyiBaslat() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMavi, contentColor = Color.Black)
                    ) {
                        Text("Onayla ve Yükle", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { vm.onayiKapat() },
                        border = BorderStroke(1.dp, NeonMavi)
                    ) {
                        Text("İptal", color = Color.White)
                    }
                }
            )
        }
    }
}

@Composable
fun SeffafDokunmaKatmani(
    modifier: Modifier = Modifier,
    aktifMi: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (aktifMi) Color(0x1F00E5FF) else Color.Transparent)
            .clickable(onClick = onClick)
    )
}

@Composable
fun GitHubSekmesiIcerik(vm: MainViewModel) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("GİTHUB DEPOLARIM & APK DURUMU", color = NeonMavi, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.depolariYenile() },
                    border = BorderStroke(1.dp, NeonMavi)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = NeonMavi, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Yenile", color = Color.White)
                }
                Button(
                    onClick = {
                        val url = if (vm.kullaniciAdi.isNotBlank())
                            "https://github.com/${vm.kullaniciAdi}?tab=repositories"
                        else "https://github.com"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMavi, contentColor = Color.Black)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Chrome'da Aç", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (vm.depoYukleniyor) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonMavi)
            }
        } else if (vm.depolar.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Listelenecek depo bulunamadı. Token bilginizi kontrol edin.", color = Color.LightGray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.depolar) { repo: RepoBilgi ->
                    val buildDurum = vm.buildDurumlari[repo.name] ?: "Kontrol ediliyor"
                    Surface(
                        color = Color(0x99041022),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonMavi.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(repo.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        text = if (repo.private) "[Gizli]" else "[Açık]",
                                        color = if (repo.private) Color(0xFFFFAB40) else NeonMavi,
                                        fontSize = 12.sp
                                    )
                                }
                                Text("Derleme: $buildDurum", color = Color(0xFFB2EBF2), fontSize = 12.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        vm.repoAdi = repo.name
                                        vm.gizliRepoMu = repo.private
                                        vm.aktifSekme = Sekme.ANA_SAYFA
                                        vm.durumMesaji = "Hedef repo seçildi: ${repo.name}"
                                    },
                                    border = BorderStroke(1.dp, NeonMavi)
                                ) {
                                    Text("Seç", color = Color.White, fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("${repo.htmlUrl}/actions")))
                                    }
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = "Actions Aç", tint = NeonMavi)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AyarlarSekmesiIcerik(vm: MainViewModel) {
    val context = LocalContext.current
    var tokenGirdi by remember { mutableStateOf<String>(vm.token) }
    var tokenGoster by remember { mutableStateOf<Boolean>(false) }
    var gizliSecim by remember { mutableStateOf<Boolean>(vm.varsayilanGizli) }
    var haricGirdi by remember { mutableStateOf<String>(vm.haricKlasorler) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GİTHUB BAĞLANTI VE UYGULAMA AYARLARI", color = NeonMavi, fontWeight = FontWeight.Bold, fontSize = 15.sp)

        OutlinedTextField(
            value = tokenGirdi,
            onValueChange = { yeniDeger: String -> tokenGirdi = yeniDeger },
            label = { Text("GitHub Personal Access Token (ghp_...)", color = Color.LightGray) },
            singleLine = true,
            visualTransformation = if (tokenGoster) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { tokenGoster = !tokenGoster }) {
                    Icon(
                        if (tokenGoster) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = NeonMavi
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonMavi,
                unfocusedBorderColor = NeonMavi.copy(alpha = 0.5f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { vm.tokenKaydetVeTestEt(tokenGirdi) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonMavi, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Kaydet ve Bağlantıyı Test Et", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    val tokenUrl = "https://github.com/settings/tokens/new?scopes=repo,workflow&description=Ares-GitHub-Yukleyici"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tokenUrl)))
                },
                border = BorderStroke(1.dp, NeonMavi)
            ) {
                Icon(Icons.Default.Key, contentDescription = null, tint = NeonMavi, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ücretsiz Token Al", color = Color.White)
            }
        }

        Text(
            text = "İpucu: Token'ı olmayan kullanıcılar 'Ücretsiz Token Al' butonuna basıp açılan GitHub sayfasında en alttaki yeşil 'Generate token' butonuna tıklayarak anahtar oluşturabilir.",
            color = Color(0xFFB2EBF2),
            fontSize = 12.sp
        )

        HorizontalDivider(color = NeonMavi.copy(alpha = 0.3f))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Varsayılan Yeni Repo Türü:", color = Color.White)
            Switch(
                checked = gizliSecim,
                onCheckedChange = { secim: Boolean -> gizliSecim = secim },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NeonMavi)
            )
            Text(if (gizliSecim) "Gizli (Private)" else "Herkese Açık (Public)", color = NeonMavi)
        }

        OutlinedTextField(
            value = haricGirdi,
            onValueChange = { yeniHaric: String -> haricGirdi = yeniHaric },
            label = { Text("Yüklemede Hariç Tutulacak Klasörler", color = Color.LightGray) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonMavi,
                unfocusedBorderColor = NeonMavi.copy(alpha = 0.5f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Button(
            onClick = { vm.ayarlarıKaydet(gizliSecim, haricGirdi) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B8D4), contentColor = Color.Black)
        ) {
            Text("Tercihleri Kaydet", fontWeight = FontWeight.Bold)
        }

        Text(vm.durumMesaji, color = NeonMavi, fontSize = 13.sp)
    }
}

@Composable
fun HakkindaSekmesiIcerik() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ARES - GİTHUB PROJE YÜKLEYİCİ v3.0", color = NeonMavi, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Tasarım ve Geliştirme: İbrahim Halil Ezen", color = Color.White, fontWeight = FontWeight.SemiBold)
        HorizontalDivider(color = NeonMavi.copy(alpha = 0.3f))
        Text("Nasıl Kullanılır?", color = NeonMavi, fontWeight = FontWeight.Bold)
        Text("1. Ana Sayfa'daki '1. GitHub Erişim Anahtarı (Token)' kutusuna veya Ayarlar sekmesine tokenınızı girin.", color = Color.White, fontSize = 13.sp)
        Text("2. 'Tabletten Proje Klasörü Seç' alanına dokunarak proje klasörünü seçin; uygulama klasör adıyla GitHub'da otomatik depo açar.", color = Color.White, fontSize = 13.sp)
        Text("3. Gizli (Private) veya Herkese Açık (Public) seçimini yapıp 'Tüm Projeyi GitHub'a Gönder' alanına dokunun ve onay penceresinden izin verin.", color = Color.White, fontSize = 13.sp)
        Text("4. Hata düzeltmesi yaptığınızda 'Düzeltilmiş Tek Dosya Seç' alanına dokunarak sadece değişen dosyayı mevcut deponun üzerine güncelleyebilirsiniz.", color = Color.White, fontSize = 13.sp)
        Text("5. Sol menüdeki 'GitHub' butonundan depolarınızın son APK derleme (Actions) durumunu canlı takip edebilirsiniz.", color = Color.White, fontSize = 13.sp)
    }
}
