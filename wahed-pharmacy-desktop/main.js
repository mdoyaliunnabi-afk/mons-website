const { app, BrowserWindow, shell, session } = require("electron");

const APP_URL = "https://mdoyaliunnabi-afk.github.io/mons-website/wahed-pharmacy/";
const APP_ORIGIN = "https://mdoyaliunnabi-afk.github.io";

app.setName("Wahed Pharmacy POS");
if (process.platform === "win32") app.setAppUserModelId("com.wahedpharmacy.pos");

function createWindow() {
  const win = new BrowserWindow({
    width: 1440,
    height: 920,
    minWidth: 900,
    minHeight: 650,
    show: false,
    autoHideMenuBar: true,
    backgroundColor: "#f3f7fc",
    title: "Wahed Pharmacy POS",
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      sandbox: true
    }
  });

  win.once("ready-to-show", () => win.show());

  // Keep the POS inside its own app window; open outside websites in the default browser.
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (url.startsWith(APP_ORIGIN)) {
      setImmediate(() => win.loadURL(url));
    } else {
      shell.openExternal(url);
    }
    return { action: "deny" };
  });

  win.webContents.on("will-navigate", (event, url) => {
    if (!url.startsWith(APP_ORIGIN)) {
      event.preventDefault();
      shell.openExternal(url);
    }
  });

  win.loadURL(APP_URL);
}

app.whenReady().then(() => {
  // Permit camera access for the POS barcode/product scanning feature.
  const ses = session.defaultSession;
  ses.setPermissionRequestHandler((_webContents, permission, callback) => {
    callback(permission === "media" || permission === "notifications");
  });
  ses.setPermissionCheckHandler((_webContents, permission) => {
    return permission === "media" || permission === "notifications";
  });

  createWindow();
  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
