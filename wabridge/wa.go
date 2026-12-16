package wa

import (
	"context"

	_ "github.com/mattn/go-sqlite3"
	"go.mau.fi/whatsmeow"
	"go.mau.fi/whatsmeow/store/sqlstore"
	"go.mau.fi/whatsmeow/types/events"
	_ "golang.org/x/mobile/bind"
)

type Listener interface {
	OnQR(code string)
	OnPairingCode(code string)
	OnStatus(status string)
}

type Session struct{ client *whatsmeow.Client }

// Start links one account. Empty phone = QR, otherwise pairing code.
func Start(dbPath string, phone string, l Listener) (*Session, error) {
	ctx := context.Background()
	db, err := sqlstore.New(ctx, "sqlite3", "file:"+dbPath+"?_foreign_keys=on", nil)
	if err != nil {
		return nil, err
	}
	dev, err := db.GetFirstDevice(ctx)
	if err != nil {
		return nil, err
	}
	c := whatsmeow.NewClient(dev, nil)
	c.AddEventHandler(func(evt interface{}) {
		switch evt.(type) {
		case *events.Connected:
			l.OnStatus("connected")
		case *events.Disconnected:
			l.OnStatus("disconnected")
		case *events.LoggedOut:
			l.OnStatus("logged out")
		}
	})
	if c.Store.ID != nil {
		if err = c.Connect(); err != nil {
			return nil, err
		}
		return &Session{c}, nil
	}
	qr, err := c.GetQRChannel(ctx)
	if err != nil {
		return nil, err
	}
	if err = c.Connect(); err != nil {
		return nil, err
	}
	go func() {
		asked := false
		for e := range qr {
			if e.Event != "code" {
				l.OnStatus(e.Event)
			} else if phone == "" {
				l.OnQR(e.Code)
			} else if !asked {
				asked = true
				code, err := c.PairPhone(ctx, phone, true, whatsmeow.PairClientChrome, "Chrome (Linux)")
				if err != nil {
					l.OnStatus("pairing failed: " + err.Error())
				} else {
					l.OnPairingCode(code)
				}
			}
		}
	}()
	return &Session{c}, nil
}

func (s *Session) Stop() { s.client.Disconnect() }
