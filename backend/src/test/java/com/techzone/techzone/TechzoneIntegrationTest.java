package com.techzone.techzone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.*;
import com.techzone.techzone.config.DataInitializer;
import com.techzone.techzone.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import com.techzone.techzone.service.VentasService;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TechzoneIntegrationTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  ObjectMapper json;

  @Autowired
  UsuarioRepository usuarios;

  @Autowired
  PasswordEncoder encoder;

  @Autowired
  DataInitializer initializer;

  @Autowired
  JdbcTemplate jdbc;

  @Autowired
  VentasService ventasService;

  String admin() throws Exception {
    return json
        .readTree(
            mvc
                .perform(
                    post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"correo\":\"admin@gmail.com\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString())
        .get("token")
        .asText();
  }

  JsonNode cliente() throws Exception {
    return json.readTree(
        mvc
            .perform(
                post("/api/auth/registro")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"dniCliente\":\"12345678\",\"nombre\":\"Juan\",\"apellido\":\"Prueba\",\"correo\":\"juan@example.com\",\"telefono\":\"999999999\",\"password\":\"Prueba123\"}"))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString());
  }

  @Test
  void creaOnceTablasYNoDuplicaNiReemplazaLaClaveDelAdmin() throws Exception {
    String hash = usuarios
        .findByCorreoIgnoreCase("admin@gmail.com")
        .orElseThrow()
        .getPasswordHash();
    assertThat(encoder.matches("admin123", hash)).isTrue();
    initializer.run();
    assertThat(usuarios.count()).isEqualTo(1);
    assertThat(
        usuarios
            .findByCorreoIgnoreCase("admin@gmail.com")
            .orElseThrow()
            .getPasswordHash())
        .isEqualTo(hash);
    assertThat(
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='PUBLIC' AND TABLE_TYPE='BASE TABLE'",
            Integer.class))
        .isEqualTo(11);
  }

  @Test
  void rolesSeActualizanEnServidorAunqueElJwtSeaAnterior() throws Exception {
    String root = admin();
    JsonNode user = cliente();
    String token = user.get("token").asText(),
        id = user.get("id").asText();
    mvc
        .perform(
            get("/api/admin/usuarios").header("Authorization", "Bearer " + token))
        .andExpect(status().isForbidden());
    mvc
        .perform(
            put("/api/admin/usuarios/" + id + "/rol")
                .header("Authorization", "Bearer " + root)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"ADMIN\"}"))
        .andDo(print())
        .andExpect(status().isOk());
    mvc
        .perform(
            get("/api/admin/usuarios").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());
    mvc
        .perform(
            put("/api/admin/usuarios/" + id + "/rol")
                .header("Authorization", "Bearer " + root)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"CLIENTE\"}"))
        .andExpect(status().isOk());
    mvc
        .perform(
            get("/api/admin/usuarios").header("Authorization", "Bearer " + token))
        .andExpect(status().isForbidden());
    assertThat(usuarios.count()).isEqualTo(2);
  }

  @Test
  void impideQuitarElUltimoAdminYElRegistroNoAceptaAdminDesdeElCliente()
      throws Exception {
    String token = admin();
    Long id = usuarios
        .findByCorreoIgnoreCase("admin@gmail.com")
        .orElseThrow()
        .getIdUsuario();
    mvc
        .perform(
            put("/api/admin/usuarios/" + id + "/rol")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"CLIENTE\"}"))
        .andExpect(status().isConflict());
    JsonNode u = cliente();
    mvc
        .perform(
            get("/api/admin/productos").header(
                "Authorization",
                "Bearer " + u.get("token").asText()))
        .andExpect(status().isForbidden());
  }

  @Test
  void stockYDineroSeMantienenAlEditarConPrecioHistoricoYRechazarCompras()
      throws Exception {

    String root = admin();

    JsonNode usuario = cliente();
    String user = usuario.get("token").asText();
    Long userId = Long.valueOf(usuario.get("id").asText());

    // 1. Crear producto de prueba
    String product = "{\"nombreProducto\":\"Memoria de prueba\",\"sku\":\"TEST-1\",\"precio\":0.10,\"stock\":10,\"idCategoria\":1,\"idMarca\":1}";

    JsonNode p = json.readTree(
        mvc.perform(
            post("/api/admin/productos")
                .header("Authorization", "Bearer " + root)
                .contentType(MediaType.APPLICATION_JSON)
                .content(product))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString());

    String pid = p.get("idProducto").asText();
    Long productoId = Long.valueOf(pid);

    // 2. Crear una venta REGISTRADA directamente mediante el servicio.
    // Esta venta permite comprobar la edición y el precio histórico.
    JsonNode registrada = json.valueToTree(
        ventasService.comprar(
            userId,
            new com.techzone.techzone.dto.Datos.Compra(
                "recojo",
                null,
                List.of(
                    new com.techzone.techzone.dto.Datos.Item(productoId, 2)))));

    String idVentaRegistrada = registrada.get("idVenta").asText();
    String idDetalleRegistrado = registrada
        .get("detalles").get(0)
        .get("idDetalle").asText();

    assertThat(registrada.get("estado").asText())
        .isEqualTo("REGISTRADA");

    // 3. Crear una imagen PNG válida para el comprobante
    byte[] png;

    try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
      ImageIO.write(
          new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB),
          "png",
          output);
      png = output.toByteArray();
    }

    // 4. Registrar otra compra mediante el checkout real
    String checkout = "{\"envio\":\"recojo\"," +
        "\"destinatario\":\"Juan Prueba\"," +
        "\"telefono\":\"999999999\"," +
        "\"metodo\":\"YAPE\"," +
        "\"totalEsperado\":0.20," +
        "\"items\":[{\"idProducto\":" + pid + ",\"cantidad\":2}]}";

    MockMultipartFile datosPart = new MockMultipartFile(
        "datos",
        "",
        MediaType.APPLICATION_JSON_VALUE,
        checkout.getBytes(java.nio.charset.StandardCharsets.UTF_8));

    MockMultipartFile comprobante = new MockMultipartFile(
        "comprobante",
        "comprobante.png",
        MediaType.IMAGE_PNG_VALUE,
        png);

    JsonNode checkoutResult = json.readTree(
        mvc.perform(
            multipart("/api/ventas/checkout")
                .file(datosPart)
                .file(comprobante)
                .header("Authorization", "Bearer " + user))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subtotal").value(0.20))
            .andReturn()
            .getResponse()
            .getContentAsString());

    String idVentaCheckout = checkoutResult
        .get("venta").get("idVenta").asText();

    String idDetalleCheckout = checkoutResult
        .get("venta").get("detalles").get(0)
        .get("idDetalle").asText();

    // 5. Verificar que la venta del checkout no se pueda editar
    mvc.perform(
        put("/api/admin/ventas/" + idVentaCheckout +
            "/detalles/" + idDetalleCheckout)
            .header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"cantidad\":3}"))
        .andExpect(status().isConflict());

    // 6. Editar el producto: nuevo precio y stock
    mvc.perform(
        put("/api/admin/productos/" + pid)
            .header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON)
            .content(product.replace("0.10", "0.99").replace("10,", "8,")))
        .andExpect(status().isOk());

    // 7. Modificar la cantidad de la venta REGISTRADA
    // Debe conservar el precio histórico de S/ 0.10
    mvc.perform(
        put("/api/admin/ventas/" + idVentaRegistrada +
            "/detalles/" + idDetalleRegistrado)
            .header("Authorization", "Bearer " + root)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"cantidad\":3}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subtotal").value(0.30));

    // 8. Verificar el stock después de editar el detalle
    mvc.perform(
        get("/api/productos/" + pid))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(7));

    // 9. Intentar cotizar una compra con cantidad inválida
    String compraInvalida = "{\"envio\":\"recojo\",\"items\":[{\"idProducto\":" +
        pid + ",\"cantidad\":0}]}";

    mvc.perform(
        post("/api/ventas/cotizar")
            .header("Authorization", "Bearer " + user)
            .contentType(MediaType.APPLICATION_JSON)
            .content(compraInvalida))
        .andExpect(status().isBadRequest());

    // 10. Intentar cotizar una cantidad superior al stock disponible
    String compraSinStock = "{\"envio\":\"recojo\",\"items\":[{\"idProducto\":" +
        pid + ",\"cantidad\":200}]}";

    mvc.perform(
        post("/api/ventas/cotizar")
            .header("Authorization", "Bearer " + user)
            .contentType(MediaType.APPLICATION_JSON)
            .content(compraSinStock))
        .andExpect(status().isConflict());

    // 11. Verificar que se registraron las dos ventas
    assertThat(
        jdbc.queryForObject("SELECT COUNT(*) FROM venta", Integer.class))
        .isEqualTo(2);
  }

}
