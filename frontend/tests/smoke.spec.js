
import { test, expect } from "@playwright/test";

test("La página principal carga correctamente", async ({ page }) => {
  await page.goto("/");

  await expect(
    page.getByRole("heading", { name: "Nuevos Ingresos" })
  ).toBeVisible();

  await expect(
    page.getByPlaceholder("Buscar producto...")
  ).toBeVisible();
});

test("El formulario de inicio de sesión funciona visualmente", async ({ page }) => {
  await page.goto("/login");

  await expect(page.locator("#correo")).toBeVisible();
  await expect(page.locator("#password")).toBeVisible();

  await expect(
    page.getByRole("button", { name: /Ingresar a mi cuenta/ })
  ).toBeVisible();
});

test("El carrito muestra su estado inicial", async ({ page }) => {
  await page.goto("/carrito");

  await expect(
    page.getByRole("heading", { name: "Carrito de compras" })
  ).toBeVisible();

  await expect(
    page.getByRole("heading", { name: "Tu carrito está vacío" })
  ).toBeVisible();
});
