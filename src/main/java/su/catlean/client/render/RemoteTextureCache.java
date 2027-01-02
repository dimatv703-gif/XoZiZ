// deobf by pusia
package su.catlean.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLConnection;
import java.net.HttpURLConnection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import kotlin.random.Random;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.glavo.webp.WebPImage;
import org.glavo.webp.WebPFrame;
import org.jetbrains.annotations.NotNull;
import su.catlean.utils.MinecraftHolder;
import su.catlean.utils.render.Identifiers;

public final class RemoteTextureCache {
   @NotNull
   public static final RemoteTextureCache INSTANCE = new RemoteTextureCache();
   @NotNull
   private static final ConcurrentHashMap<String, Identifier> map = new ConcurrentHashMap();
   @NotNull
   private static final ConcurrentHashMap map2 = new ConcurrentHashMap();
   @NotNull
   private static final Identifier catlean = Identifiers.computeIdentifier("catlean", "textures/ui/windows/config.png");
   private static int value;
   private static final Set<String> loggedFailures = ConcurrentHashMap.newKeySet();

   private RemoteTextureCache() {
   }

   @NotNull
   public final Identifier computeIdentifier(String url) {
      Identifier url2 = (Identifier)map.get(url);
      if (url2 != null) {
         return url2;
      } else {
         CompletableFuture ifAbsent = (CompletableFuture)map2.computeIfAbsent(
            url,
            arg -> {
               CompletableFuture completableFuture = new CompletableFuture();
               new Thread(
                     () -> {
                        String responseInfo = "response not received";
                        try {
                           Identifier identifier = Identifiers.computeIdentifier("catlean-img-" + (int)(Random.Default.nextFloat() * 100000));
                           URLConnection connection = URI.create(url).toURL().openConnection();
                           connection.setConnectTimeout(10000);
                           connection.setReadTimeout(15000);
                           connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36");
                           connection.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8");
                           int status = -1;
                           if (connection instanceof HttpURLConnection http) {
                              status = http.getResponseCode();
                           }
                           String contentType = connection.getContentType();
                           String finalUrl = connection.getURL().toString();
                           if (status != -1 && (status < 200 || status >= 300)) {
                              responseInfo = "HTTP " + status + ", Content-Type=" + contentType + ", final URL=" + finalUrl;
                              throw new java.io.IOException("Cover HTTP " + status);
                           }
                           byte[] imageBytes;
                           try (InputStream stream = connection.getInputStream()) {
                              imageBytes = stream.readAllBytes();
                           }
                           StringBuilder signature = new StringBuilder();
                           for (int i = 0; i < Math.min(imageBytes.length, 16); i++) {
                              if (i > 0) signature.append(' ');
                              signature.append(String.format("%02X", imageBytes[i] & 0xFF));
                           }
                           responseInfo = "HTTP " + status + ", Content-Type=" + contentType
                              + ", final URL=" + finalUrl + ", bytes=" + imageBytes.length
                              + ", first bytes=" + signature;
                           boolean webpSignature = imageBytes.length >= 12
                              && imageBytes[0] == 'R' && imageBytes[1] == 'I'
                              && imageBytes[2] == 'F' && imageBytes[3] == 'F'
                              && imageBytes[8] == 'W' && imageBytes[9] == 'E'
                              && imageBytes[10] == 'B' && imageBytes[11] == 'P';
                           NativeImage read;
                           if (webpSignature || (contentType != null && contentType.toLowerCase(java.util.Locale.ROOT).contains("image/webp"))) {
                              WebPImage decoded = WebPImage.read(new ByteArrayInputStream(imageBytes));
                              WebPFrame frame = decoded.getFirstFrame();
                              int width = frame.getWidth();
                              int height = frame.getHeight();
                              if (width <= 0 || height <= 0 || (long) width * height > 16777216L) {
                                 throw new java.io.IOException("Invalid/oversized WebP dimensions: " + width + "x" + height);
                              }
                              read = new NativeImage(width, height, false);
                              int[] pixels = frame.getArgbArray();
                              for (int y = 0; y < height; y++) {
                                 for (int x = 0; x < width; x++) {
                                    int argb = pixels[y * width + x];
                                    int abgr = (argb & 0xFF00FF00) | ((argb & 0x00FF0000) >>> 16) | ((argb & 0x000000FF) << 16);
                                    read.setPixelRGBA(x, y, abgr);
                                 }
                              }
                              System.out.println("[MuzikLV] WebP decoded: " + width + "x" + height);
                           } else {
                              try (InputStream stream = new ByteArrayInputStream(imageBytes)) {
                                 read = NativeImage.read(stream);
                              }
                           }
                           if (read == null) throw new java.io.IOException("Unsupported/empty cover image");
                           System.out.println("[MuzikLV] Cover decoded: " + responseInfo + " (" + read.getWidth() + "x" + read.getHeight() + ")");
                           value++;
                           int value2 = value;
                           MinecraftHolder.getMinecraft()
                              .execute(
                                 () -> {
                                    MinecraftHolder.getMinecraft()
                                       .getTextureManager()
                                       .register(identifier, (AbstractTexture)(new DynamicTexture(() -> "ctl_dyn_texture_" + value2, read)));
                                    map.put(url, identifier);
                                    completableFuture.complete(identifier);
                                    map2.remove(url);
                                 }
                              );
                        } catch (Exception exception) {
                           if (loggedFailures.add(url)) {
                              System.err.println("[MuzikLV] Cover load failed for " + url + ": " + exception + "; " + responseInfo);
                           }
                           completableFuture.complete(catlean);
                           map2.remove(url);
                        }
                     }
                  )
                  .start();
               return completableFuture;
            }
         );
         return catlean;
      }
   }

   @NotNull
   public final BufferedImage fetchHeight(BufferedImage image) {
      int width = image.getWidth();
      int height = image.getHeight();
      int value2 = Math.min(width, height);
      int value3 = (width - value2) / 2;
      int value4 = (height - value2) / 2;
      return image.getSubimage(value3, value4, value2, value2);
   }
}