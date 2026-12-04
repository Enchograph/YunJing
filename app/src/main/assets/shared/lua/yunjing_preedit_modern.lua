local m1 = {
  ["0"] = "p",
  ["1"] = "pʰ",
  ["2"] = "f",
  ["3"] = "m",
  ["5"] = "t",
  ["6"] = "tʰ",
  ["8"] = "n",
  ["F"] = "tɕ",
  ["G"] = "tsʰ",
  ["H"] = "ts",
  ["I"] = "ɕ",
  ["N"] = "s",
  ["P"] = "tʂ",
  ["Q"] = "tʂʰ",
  ["S"] = "ʂ",
  ["U"] = "k",
  ["V"] = "kʰ",
  ["W"] = "tɕʰ",
  ["Z"] = "",
  ["a"] = "x",
  ["e"] = "l",
  ["f"] = "ʐ",
}

local m2 = {
  ["0"] = "ɿ",
  ["5"] = "o",
  ["A"] = "u",
  ["C"] = "a",
  ["F"] = "iɛ",
  ["K"] = "ʅ",
  ["L"] = "ə",
  ["M"] = "i",
  ["P"] = "io",
  ["U"] = "ʊ",
  ["V"] = "y",
  ["b"] = "ɤ",
  ["c"] = "e",
  ["h"] = "ua",
  ["j"] = "ue",
  ["l"] = "uo",
  ["m"] = "ia",
  ["q"] = "yʊ",
  ["r"] = "yɛ",
  ["u"] = "uə",
}

local m3 = {
  ["0"] = "轻",
  ["1"] = "一",
  ["2"] = "三",
  ["3"] = "四",
  ["4"] = "二",
  ["5"] = "i̯轻",
  ["6"] = "i̯一",
  ["7"] = "i̯三",
  ["8"] = "i̯四",
  ["9"] = "i̯二",
  ["A"] = "u̯轻",
  ["B"] = "u̯一",
  ["C"] = "u̯三",
  ["D"] = "u̯四",
  ["E"] = "u̯二",
  ["K"] = "n轻",
  ["L"] = "n一",
  ["M"] = "n三",
  ["N"] = "n四",
  ["O"] = "n二",
  ["P"] = "ŋ轻",
  ["Q"] = "ŋ一",
  ["R"] = "ŋ三",
  ["S"] = "ŋ四",
  ["T"] = "ŋ二",
  ["U"] = "ɻ轻",
  ["V"] = "ɻ一",
  ["W"] = "ɻ三",
  ["X"] = "ɻ四",
  ["Y"] = "ɻ二",
}

local function filter(input, env)
  for cand in input:iter() do
    local code = (cand.preedit or ""):gsub("%s+", "")
    if #code > 0 then
      local out = {}
      local i = 1
      while i <= #code do
        local n = math.min(3, #code - i + 1)
        local piece = ""
        for j = 1, n do
          local symbol = code:sub(i + j - 1, i + j - 1)
          local mapping = m1
          if j == 2 then
            mapping = m2
          elseif j == 3 then
            mapping = m3
          end
          piece = piece .. (mapping[symbol] or symbol)
        end
        out[#out + 1] = piece
        i = i + n
      end
      cand.preedit = table.concat(out, " ")
    end
    yield(cand)
  end
end

return filter
