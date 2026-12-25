-- Put this file and a one-line role.txt on each advanced computer.
-- Attach a two-by-two advanced monitor directly above it.
-- Press Q in the computer terminal to clear the display and shut down.
sleep(0.45)
local m = peripheral.wrap("top") or term
if m.setTextScale then m.setTextScale(1) end
local w, h = m.getSize()
local file = assert(fs.open("role.txt", "r"), "Missing role.txt")
local role = file.readLine() or "UNASSIGNED"
file.close()
local color = role == "SORTER" and colors.cyan or colors.orange
local function line(y, value, fg, bg)
    m.setBackgroundColor(bg or colors.black)
    m.setTextColor(fg)
    m.setCursorPos(1, y)
    m.clearLine()
    m.setCursorPos(math.max(1, math.floor((w - #value) / 2) + 1), y)
    m.write(value)
end

m.setBackgroundColor(colors.black)
m.clear()
line(1, "CC / FIELD UNIT", colors.black, color)
line(3, (os.getComputerLabel() or "CC") .. " #" .. os.getComputerID(), colors.white)
line(5, role, color)
line(h, "ONLINE", colors.black, color)
local n = 0
while true do
    line(7, string.rep("=", n) .. string.rep("-", 12 - n), color)
    n = (n + 1) % 13
    local timer = os.startTimer(0.24)
    while true do
        local event, key = os.pullEvent()
        if event == "key" and key == keys.q then
            m.setBackgroundColor(colors.black)
            m.clear()
            os.shutdown()
        end
        if event == "timer" and key == timer then break end
    end
end
