package local.shiftflow.demo;
import android.content.*;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import java.nio.charset.StandardCharsets;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

/** Local, independently encrypted cash book. Never logs or exports cash data. */
final class CashStore {
 private static final String PREF="shiftflow-cash-private-v1",KEY="cash-book",ALIAS="shiftflow.cash.aes.v1";
 private static final int LIMIT=12000000;
 private static final byte[] AAD="ShiftFlow.cash-book.v1".getBytes(StandardCharsets.UTF_8);
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
 private static SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias(ALIAS)){
   if(!create)throw new IllegalStateException("Key unavailable");
   KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
    .setRandomizedEncryptionRequired(true).build());
   return g.generateKey();
  }
  return (SecretKey)ks.getKey(ALIAS,null);
 }
 static synchronized String read(Context c){
  String raw=prefs(c).getString(KEY,"");if(raw.isEmpty())return "";
  try{
   if(raw.length()>LIMIT*2)throw new IllegalArgumentException();
   JSONObject enc=new JSONObject(raw);if(enc.getInt("v")!=1)throw new IllegalArgumentException();
   byte[] iv=Base64.decode(enc.getString("iv"),Base64.NO_WRAP),ciphertext=Base64.decode(enc.getString("data"),Base64.NO_WRAP);
   if(iv.length!=12)throw new IllegalArgumentException();
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,iv));cipher.updateAAD(AAD);
   String value=new String(cipher.doFinal(ciphertext),StandardCharsets.UTF_8);
   if(value.length()>LIMIT||new JSONObject(value).getInt("version")!=1)throw new IllegalArgumentException();
   return value;
  }catch(Exception e){return "!error";}
 }
 static synchronized boolean save(Context c,String raw){
  if(raw==null||raw.length()>LIMIT||raw.isEmpty())return false;
  try{
   JSONObject book=new JSONObject(raw);
   if(book.getInt("version")!=1||book.optJSONObject("settings")==null||book.optJSONObject("markers")==null||book.optJSONArray("history")==null)return false;
   // Never replace an existing book if its key or ciphertext cannot be read.
   boolean exists=!prefs(c).getString(KEY,"").isEmpty();
   if(exists&&"!error".equals(read(c)))return false;
   Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(!exists));cipher.updateAAD(AAD);
   byte[] encrypted=cipher.doFinal(raw.getBytes(StandardCharsets.UTF_8)),iv=cipher.getIV();
   if(iv.length!=12)return false;
   JSONObject enc=new JSONObject();enc.put("v",1);enc.put("iv",Base64.encodeToString(iv,Base64.NO_WRAP));enc.put("data",Base64.encodeToString(encrypted,Base64.NO_WRAP));
   return prefs(c).edit().putString(KEY,enc.toString()).commit();
  }catch(Exception e){return false;}
 }
}
