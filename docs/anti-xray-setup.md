# Paper Anti-Xray Setup

MyLabSMP uses Paper's built-in Anti-Xray system. This setting must be enabled in the Paper server configuration; a plugin cannot safely rewrite the host's server-wide configuration.

Open `config/paper-world-defaults.yml` and set the following section (merge it with the existing file; do not delete the other settings):

```yaml
anticheat:
  anti-xray:
    enabled: true
    engine-mode: 1
    max-block-height: 320
    update-radius: 2
    lava-obscures: false
    use-permission: false
```

If a world has its own `paper-world.yml`, check whether it overrides the defaults. Restart the Paper server after changing the file.

Engine mode 1 replaces hidden ores with fake stone-like blocks when chunks are sent to players. It is the lighter option for a small survival server. Paper's engine mode 2 is stronger but can use more CPU.

Official documentation: https://docs.papermc.io/paper/anti-xray/
