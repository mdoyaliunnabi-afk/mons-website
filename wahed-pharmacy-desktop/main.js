const { app, BrowserWindow, shell } = require("electron");

const APP_URL = "https://mdoyaliunnabi-afk.github.io/mons-website/wahed-pharmacy/";

function createWindow() {
  const win = new BrowserWindow({
    width: 1440,
    height: 920,
    minWidth: 900,
    minHeight: 650,
    show: false,
    autoHideMenuBar: true,
    backgroundColor: "#ffffff",
    title: "Wahed Pharmacy POS",
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      sandbox: true
    }
  });

  win.once("ready-to-show", () => win.show());
  win.webContents.setWindowOpenHandler(({ url }) => {
    shell.openExternal(url);
    return { action: "deny" };
  });
  win.loadURL(APP_URL);
}

app.setName("Wahed Pharmacy POS");
if (process.platform === "win32") {
  app.setAppUserModelId("com.wahedpharmacy.pos");
}
app.whenReady().then(() => {
  createWindow();
  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});
app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
